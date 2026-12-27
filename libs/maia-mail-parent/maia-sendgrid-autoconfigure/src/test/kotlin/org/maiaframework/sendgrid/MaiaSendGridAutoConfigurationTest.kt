package org.maiaframework.sendgrid

import com.sendgrid.SendGridAPI
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.mail.EmailFacade
import org.maiaframework.mail.EmailService
import org.maiaframework.mail.FileEmailService
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.thymeleaf.TemplateEngine


class MaiaSendGridAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MaiaSendGridAutoConfiguration::class.java))
        .withBean(TemplateEngine::class.java, { TemplateEngine() })


    private val contextRunnerWithSendGrid = contextRunner
        .withBean(SendGridAPI::class.java, { mockk<SendGridAPI>() })


    @Test
    fun `sends through SendGrid by default`() {

        contextRunnerWithSendGrid.run {
            assertThat(it).getBean(EmailService::class.java).isInstanceOf(SendGridEmailService::class.java)
            assertThat(it).hasSingleBean(EmailFacade::class.java)
        }

    }


    @Test
    fun `startup fails when there is no SendGrid client to send with`() {

        contextRunner.run { assertThat(it).hasFailed().failure.hasStackTraceContaining("SendGridAPI") }

    }


    @Test
    fun `file delivery saves emails to files and needs no SendGrid client`() {

        contextRunner
            .withPropertyValues("maia.mail.delivery=file", "maia.mail.file.base-dir=emails")
            .run {
                assertThat(it).getBean(EmailService::class.java).isInstanceOf(FileEmailService::class.java)
                assertThat(it).hasSingleBean(EmailFacade::class.java)
            }

    }


    @Test
    fun `file delivery wins even when a SendGrid client is available`() {

        contextRunnerWithSendGrid
            .withPropertyValues("maia.mail.delivery=file", "maia.mail.file.base-dir=emails")
            .run { assertThat(it).getBean(EmailService::class.java).isInstanceOf(FileEmailService::class.java) }

    }


    @Test
    fun `startup fails when file delivery has no directory`() {

        contextRunner
            .withPropertyValues("maia.mail.delivery=file")
            .run { assertThat(it).hasFailed().failure.hasStackTraceContaining("maia.mail.file.base-dir") }

    }


    @Test
    fun `startup fails when the delivery is not recognised`() {

        contextRunnerWithSendGrid
            .withPropertyValues("maia.mail.delivery=pigeon")
            .run { assertThat(it).hasFailed().failure.hasStackTraceContaining("maia.mail.delivery") }

    }


}

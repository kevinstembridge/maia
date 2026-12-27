package org.maiaframework.sendgrid

import com.sendgrid.SendGridAPI
import org.maiaframework.mail.EmailFacade
import org.maiaframework.mail.EmailService
import org.maiaframework.mail.FileEmailService
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.thymeleaf.TemplateEngine

@Configuration
@ConditionalOnClass(SendGridEmailService::class)
@EnableConfigurationProperties(MaiaMailProperties::class)
class MaiaSendGridAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun emailService(
        properties: MaiaMailProperties,
        sendGridApi: ObjectProvider<SendGridAPI>
    ): EmailService {

        return when (properties.delivery) {
            MaiaMailProperties.Delivery.SENDGRID -> SendGridEmailService(sendGridApi.getObject())
            MaiaMailProperties.Delivery.FILE -> fileEmailService(properties)
        }

    }


    private fun fileEmailService(properties: MaiaMailProperties): FileEmailService {

        val baseDir = properties.file.baseDir
            ?: throw IllegalStateException("Expecting maia.mail.file.base-dir to be configured.")

        return FileEmailService(baseDir.toPath())

    }


    @Bean
    @ConditionalOnMissingBean
    fun emailFacade(
        emailService: EmailService,
        templateEngine: TemplateEngine
    ): EmailFacade {

        return EmailFacade(emailService, templateEngine)

    }


}

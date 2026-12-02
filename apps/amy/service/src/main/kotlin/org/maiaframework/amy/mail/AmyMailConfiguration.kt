package org.maiaframework.amy.mail

import com.sendgrid.Request
import com.sendgrid.Response
import com.sendgrid.SendGrid
import com.sendgrid.SendGridAPI
import org.maiaframework.common.logging.getLogger
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import jakarta.annotation.PostConstruct


/**
 * The SendGrid client amy sends with. Exactly one of these exists in a running amy: the real client when an API key is
 * configured, or (in the "dev" profile, only when no key is configured) one that logs each email instead of sending
 * it. With neither, there is no client and sending an email fails, which the account service reports; the "emailStub"
 * profile used by tests supplies its own client.
 */
@Configuration
class AmyMailConfiguration {


    @Bean
    @ConditionalOnExpression("'\${amy.mail.sendgrid-api-key:}' != ''")
    fun sendGridApi(properties: AmyMailProperties): SendGridAPI {

        return SendGrid(properties.sendgridApiKey)

    }


    @Bean
    @Profile("dev")
    @ConditionalOnExpression("'\${amy.mail.sendgrid-api-key:}' == ''")
    fun loggingSendGridApi(): SendGridAPI {

        return LoggingSendGridApi()

    }


}


/** The "dev" profile logs links, so it must never run beside a real key. */
@Configuration
@Profile("dev")
class DevProfileGuard(private val properties: AmyMailProperties) {


    @PostConstruct
    fun refuseWhenKeyConfigured() {

        check(this.properties.sendgridApiKey.isBlank()) {
            "The dev profile logs email links and must not be active when amy.mail.sendgrid-api-key is set"
        }

    }


}


/** Writes each email (and so its link) to the log instead of sending it. Only the "dev" profile uses it. */
class LoggingSendGridApi : SendGridAPI {


    private val logger = getLogger<LoggingSendGridApi>()


    override fun api(request: Request): Response {

        this.logger.info("DEV MAIL (not sent): {}", request.body)
        return Response(202, "", emptyMap())

    }


    override fun initialize(auth: String?, host: String?) = Unit

    override fun getLibraryVersion(): String = "dev"

    override fun getVersion(): String = "dev"

    override fun setVersion(version: String?) = Unit

    override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()

    override fun addRequestHeader(key: String?, value: String?): MutableMap<String, String> = mutableMapOf()

    override fun removeRequestHeader(key: String?): MutableMap<String, String> = mutableMapOf()

    override fun getHost(): String = "dev"

    override fun setHost(host: String?) = Unit

    override fun makeCall(request: Request?): Response = Response(202, "", emptyMap())


}

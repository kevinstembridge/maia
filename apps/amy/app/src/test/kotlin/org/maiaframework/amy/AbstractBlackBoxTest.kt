package org.maiaframework.amy

import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.BeforeAll
import org.maiaframework.mail.EmailAsserter
import org.maiaframework.mail.SendGridApiStub
import java.time.Instant
import org.junit.jupiter.api.TestInstance
import org.maiaframework.amy.jira.fake.FakeJiraServer
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.test.web.servlet.assertj.MvcTestResult
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.web.context.WebApplicationContext
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers


@SpringBootTest(
    properties = [
        "debug=false",
        "amy.admin.email=admin@amy.test",
        "amy.admin.password=correct-horse-battery-staple",
        "amy.mail.from-address=amy@amy.test",
        "amy.mail.public-base-url=http://amy.test",
    ],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
@ActiveProfiles("test", "emailStub")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Testcontainers
abstract class AbstractBlackBoxTest {


    @Autowired
    private lateinit var webAppContext: WebApplicationContext


    protected lateinit var mockMvc: MockMvcTester


    @Autowired
    protected lateinit var emailStub: SendGridApiStub


    @BeforeAll
    fun initMockMvc() {
        this.mockMvc = MockMvcTester.from(this.webAppContext) { builder: DefaultMockMvcBuilder ->
            builder.apply<DefaultMockMvcBuilder>(springSecurity()).build()
        }
    }


    /** The most recent email sent to [recipient]; the stub keeps every email of the test JVM, so tests use unique addresses. */
    protected fun latestEmailTo(recipient: String): EmailAsserter? {

        return this.emailStub.getEmailsSince(Instant.EPOCH)
            .lastOrNull { email -> email.recipientEmailAddresses.any { it.value == recipient } }

    }


    /** The token in the link of the latest email sent to [recipient], as the person would get it by clicking it. */
    protected fun tokenEmailedTo(recipient: String): String {

        val body = latestEmailTo(recipient)?.body ?: throw AssertionError("No email was sent to $recipient")
        return Regex("""/set-password\?token=([A-Za-z0-9_-]+)""").find(body)?.groupValues?.get(1)
            ?: throw AssertionError("No set-password link in the email to $recipient")

    }


    protected fun `fetch CSRF cookie`(): Cookie {

        val result = mockMvc.get().uri("/csrf").exchange()
        return result.response.cookies.first { it.name == "XSRF-TOKEN" }

    }


    protected fun login(
        email: String,
        password: String,
        session: MockHttpSession = MockHttpSession()
    ): MvcTestResult {

        val csrfCookie = `fetch CSRF cookie`()

        return mockMvc.post().uri("/api/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"emailAddress":"$email","password":"$password"}""")
            .header("X-XSRF-TOKEN", csrfCookie.value)
            .cookie(csrfCookie)
            .session(session)
            .exchange()

    }


    protected fun signedIn(email: String, password: String): MockHttpSession {

        val session = MockHttpSession()
        org.assertj.core.api.Assertions.assertThat(login(email, password, session)).hasStatusOk()
        return session

    }


    /** Sends a state-changing or reading request with the CSRF cookie and header the app expects. */
    protected fun send(method: String, uri: String, session: MockHttpSession, body: String? = null): MvcTestResult {

        val csrf = `fetch CSRF cookie`()

        val request = when (method) {
            "POST" -> mockMvc.post()
            "PUT" -> mockMvc.put()
            "DELETE" -> mockMvc.delete()
            else -> mockMvc.get()
        }.uri(uri)
            .session(session)
            .header("X-XSRF-TOKEN", csrf.value)
            .cookie(csrf)

        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body)
        }

        return request.exchange()

    }


    companion object {

        /** One fake Jira for the whole test JVM: amy is pointed at it, so no test needs a live Jira or a token. */
        @JvmStatic
        val fakeJira: FakeJiraServer = FakeJiraServer(FakeJiraSites.la())

        @JvmStatic
        @DynamicPropertySource
        fun jiraProperties(registry: DynamicPropertyRegistry) {
            registry.add("amy.jira.base-url") { fakeJira.baseUrl }
            registry.add("amy.jira.email") { FakeJiraServer.DEFAULT_EMAIL }
            registry.add("amy.jira.token") { FakeJiraServer.DEFAULT_TOKEN }
            registry.add("amy.jira.health-timeout") { "1s" }
            // The embedded Hazelcast node has no port auto-increment, and the test JVM caches several contexts, so each gets its own free port
            registry.add("amy.hazelcast.port") { java.net.ServerSocket(0).use { it.localPort } }
        }

        const val ADMIN_EMAIL = "admin@amy.test"
        const val ADMIN_PASSWORD = "correct-horse-battery-staple"

        @Container
        @ServiceConnection
        @JvmStatic
        val postgresql = SingletonPostgresqlContainer.instance

    }


}

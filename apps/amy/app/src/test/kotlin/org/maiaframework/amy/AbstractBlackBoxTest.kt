package org.maiaframework.amy

import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.BeforeAll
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
    ],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Testcontainers
abstract class AbstractBlackBoxTest {


    @Autowired
    private lateinit var webAppContext: WebApplicationContext


    protected lateinit var mockMvc: MockMvcTester


    @BeforeAll
    fun initMockMvc() {
        this.mockMvc = MockMvcTester.from(this.webAppContext) { builder: DefaultMockMvcBuilder ->
            builder.apply<DefaultMockMvcBuilder>(springSecurity()).build()
        }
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

        const val ADMIN_EMAIL = "sysadmin@amy.local"
        const val ADMIN_PASSWORD = "amy_password"

        @Container
        @ServiceConnection
        @JvmStatic
        val postgresql = SingletonPostgresqlContainer.instance

    }


}

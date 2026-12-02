package org.maiaframework.amy

import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.ActiveProfiles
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


    companion object {

        const val ADMIN_EMAIL = "admin@amy.test"
        const val ADMIN_PASSWORD = "correct-horse-battery-staple"

        @Container
        @ServiceConnection
        @JvmStatic
        val postgresql = SingletonPostgresqlContainer.instance

    }


}

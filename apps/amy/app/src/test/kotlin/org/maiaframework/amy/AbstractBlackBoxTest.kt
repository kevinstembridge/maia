package org.maiaframework.amy

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.web.context.WebApplicationContext
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers


@SpringBootTest(
    properties = ["debug=false"],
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
        this.mockMvc = MockMvcTester.from(this.webAppContext)
    }


    companion object {

        @Container
        @ServiceConnection
        @JvmStatic
        val postgresql = SingletonPostgresqlContainer.instance

    }


}

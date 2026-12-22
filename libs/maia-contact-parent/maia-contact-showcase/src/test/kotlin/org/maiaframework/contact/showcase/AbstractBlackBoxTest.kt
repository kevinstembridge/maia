package org.maiaframework.contact.showcase

import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers


@SpringBootTest
@Testcontainers
abstract class AbstractBlackBoxTest {


    companion object {


        @Container
        @ServiceConnection
        val postgresqlContainer = SingletonPostgresqlContainer.instance.also { it.start() }


    }


}

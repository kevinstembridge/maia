package org.maiaframework.amy.config

import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.json.StringTrimmingDeserializer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations
import java.time.Clock
import tools.jackson.databind.module.SimpleModule


@Configuration
@ComponentScan(basePackages = [
    "org.maiaframework.http",
    "org.maiaframework.json",
    "org.maiaframework.mail",
    "org.maiaframework.props",
    "org.maiaframework.webapp"
])
class AmyAppConfiguration {


    @Bean
    fun stringTrimmingModule(): SimpleModule {

        return SimpleModule().addDeserializer(String::class.java, StringTrimmingDeserializer())

    }


    @Bean
    fun jdbcOps(jdbcOps: NamedParameterJdbcOperations): JdbcOps {

        return JdbcOps(jdbcOps)

    }


    @Bean
    fun clock(): Clock {

        return Clock.systemUTC()

    }


    @Bean
    fun angularRoutingExcludedPaths(): Set<String> {

        return setOf("/actuator")

    }


}

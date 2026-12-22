package org.maiaframework.contact.showcase

import org.maiaframework.jdbc.JdbcOps
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcOperations


@SpringBootApplication
class ContactShowcaseMain {


    @Bean
    fun jdbcOps(jdbcOps: NamedParameterJdbcOperations): JdbcOps {

        return JdbcOps(jdbcOps)

    }


}


fun main() {

    runApplication<ContactShowcaseMain>()

}

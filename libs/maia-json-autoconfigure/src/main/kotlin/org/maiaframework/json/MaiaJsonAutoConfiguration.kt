package org.maiaframework.json

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration
import org.springframework.context.annotation.Bean
import tools.jackson.databind.json.JsonMapper


@AutoConfiguration(after = [JacksonAutoConfiguration::class])
class MaiaJsonAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun jsonFacade(jsonMapper: JsonMapper): JsonFacade {

        return JsonFacade(jsonMapper)

    }


}

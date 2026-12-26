package org.maiaframework.props

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnClass(MaiaPropsEndpoint::class)
class MaiaPropsWebAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun maiaPropsEndpoint(propsManager: PropsManager): MaiaPropsEndpoint {

        return MaiaPropsEndpoint(propsManager)

    }


}

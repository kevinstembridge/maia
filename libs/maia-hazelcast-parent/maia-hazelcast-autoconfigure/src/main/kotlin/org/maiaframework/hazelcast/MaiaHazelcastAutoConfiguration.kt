package org.maiaframework.hazelcast

import org.maiaframework.hazelcast.refresh.HazelcastRefreshCollector
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean


@AutoConfiguration
class MaiaHazelcastAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun hazelcastRefreshCollector(): HazelcastRefreshCollector {

        return HazelcastRefreshCollector()

    }


}

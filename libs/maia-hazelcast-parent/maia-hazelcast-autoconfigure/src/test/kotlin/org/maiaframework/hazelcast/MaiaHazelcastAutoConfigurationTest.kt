package org.maiaframework.hazelcast

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.hazelcast.refresh.HazelcastRefreshCollector
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration


class MaiaHazelcastAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MaiaHazelcastAutoConfiguration::class.java))


    @Test
    fun `registers exactly one refresh collector without any component scan`() {

        contextRunner.run { context ->

            assertThat(context).hasSingleBean(HazelcastRefreshCollector::class.java)

        }

    }


    @Test
    fun `a user-defined refresh collector replaces the default`() {

        contextRunner.withUserConfiguration(CustomCollectorConfiguration::class.java).run { context ->

            assertThat(context).hasSingleBean(HazelcastRefreshCollector::class.java)
            assertThat(context.getBean(HazelcastRefreshCollector::class.java))
                .isSameAs(context.getBean(CustomCollectorConfiguration::class.java).collector)

        }

    }


    @Configuration
    class CustomCollectorConfiguration {

        val collector = HazelcastRefreshCollector()

        @Bean
        fun customCollector(): HazelcastRefreshCollector = collector

    }


}

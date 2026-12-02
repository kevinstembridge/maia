package org.maiaframework.amy.config

import com.hazelcast.config.Config
import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.json.StringTrimmingDeserializer
import org.maiaframework.toggles.FeatureToggleProvider
import org.springframework.beans.factory.annotation.Value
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
    "org.maiaframework.toggles",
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


    /**
     * The toggles repository caches in a Hazelcast map, so amy runs one embedded node. Every way of joining a cluster is
     * switched off: it never looks for, or talks to, another member. The cache holds only the toggles' own entities.
     */
    @Bean
    fun amyHazelcastNodeConfig(
        amyHazelcastConfig: org.maiaframework.amy.hazelcast.HazelcastConfig,
        togglesHazelcastConfig: org.maiaframework.toggles.hazelcast.HazelcastConfig,
        @Value("\${amy.hazelcast.port:5801}") port: Int
    ): Config {

        val config = Config()
        config.clusterName = "amy"
        config.setProperty("hazelcast.phone.home.enabled", "false")

        config.setProperty("hazelcast.socket.bind.any", "false")
        config.networkConfig.port = port
        config.networkConfig.isPortAutoIncrement = false
        config.networkConfig.interfaces.setEnabled(true).addInterface("127.0.0.1")

        val join = config.networkConfig.join
        join.multicastConfig.isEnabled = false
        join.tcpIpConfig.isEnabled = false
        join.autoDetectionConfig.isEnabled = false

        val compactSerializationConfig = config.serializationConfig.compactSerializationConfig
        (amyHazelcastConfig.serializers + togglesHazelcastConfig.serializers).forEach { compactSerializationConfig.addSerializer(it) }
        (amyHazelcastConfig.mapConfigs + togglesHazelcastConfig.mapConfigs).forEach { config.addMapConfig(it) }

        return config

    }


    /** amy has no feature toggles of its own yet; adding the first is a Feature object listed here. */
    @Bean
    fun amyFeatureToggleProvider(): FeatureToggleProvider {

        return FeatureToggleProvider()

    }


}

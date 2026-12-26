package org.maiaframework.toggles

import com.hazelcast.core.HazelcastInstance
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.json.MaiaJsonAutoConfiguration
import org.maiaframework.problem.MaiaProblems
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.context.annotation.ImportCandidates
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.context.annotation.Configuration
import org.springframework.core.type.filter.AnnotationTypeFilter
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.json.JsonMapper
import javax.sql.DataSource


class MaiaTogglesWebAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(CollaboratorsConfiguration::class.java)
        .withConfiguration(
            AutoConfigurations.of(
                MaiaJsonAutoConfiguration::class.java,
                MaiaTogglesAutoConfiguration::class.java,
                MaiaTogglesWebAutoConfiguration::class.java
            )
        )


    /** Finds the endpoints on the classpath, so that a newly generated one that isn't auto-configured fails this test. */
    @Test
    fun `registers every toggles endpoint without component scanning`() {

        val scanner = ClassPathScanningCandidateComponentProvider(false)
        scanner.addIncludeFilter(AnnotationTypeFilter(RestController::class.java))
        val endpointClassNames = scanner.findCandidateComponents("org.maiaframework.toggles").map { it.beanClassName }

        assertThat(endpointClassNames).hasSizeGreaterThanOrEqualTo(4)

        this.contextRunner.run { context ->

            assertThat(context).hasNotFailed()

            endpointClassNames.forEach { className ->
                assertThat(context.getBeansOfType(Class.forName(className))).describedAs(className).hasSize(1)
            }

        }

    }


    @Test
    fun `is listed as an auto-configuration`() {

        val candidates = ImportCandidates.load(AutoConfiguration::class.java, javaClass.classLoader)

        assertThat(candidates).contains(MaiaTogglesWebAutoConfiguration::class.java.name)

    }


    @Configuration
    class CollaboratorsConfiguration {


        @Bean
        fun dataSource(): DataSource = mockk(relaxed = true)


        @Bean
        fun hazelcastInstance(): HazelcastInstance = mockk(relaxed = true)


        @Bean
        fun jsonMapper(): JsonMapper = JsonMapper.builder().build()


        @Bean
        fun maiaProblems(): MaiaProblems = MaiaProblems { "https://example.com/problems/" }


        @Bean
        fun featureToggleProvider(): FeatureToggleProvider = FeatureToggleProvider()


    }


}

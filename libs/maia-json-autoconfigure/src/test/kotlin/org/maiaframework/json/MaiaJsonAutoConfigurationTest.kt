package org.maiaframework.json

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.context.annotation.ImportCandidates
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.FilterType


class MaiaJsonAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(
            AutoConfigurations.of(
                JacksonAutoConfiguration::class.java,
                MaiaJsonAutoConfiguration::class.java
            )
        )


    @Test
    fun `registers the JSON facade without component scanning`() {

        this.contextRunner.run { context ->
            assertThat(context).hasSingleBean(JsonFacade::class.java)
        }

    }


    @Test
    fun `backs off when an application component scans the JSON package`() {

        this.contextRunner
            .withUserConfiguration(ScanningConfiguration::class.java)
            .run { context ->
                assertThat(context).hasNotFailed()
                assertThat(context).hasSingleBean(JsonFacade::class.java)
            }

    }


    @Test
    fun `is listed as an auto-configuration`() {

        val candidates = ImportCandidates.load(AutoConfiguration::class.java, javaClass.classLoader)

        assertThat(candidates).contains(MaiaJsonAutoConfiguration::class.java.name)

    }


    /** A plain scan, which unlike `@SpringBootApplication` also picks up the auto-configuration class itself. */
    @Configuration
    @ComponentScan(
        basePackages = ["org.maiaframework.json"],
        excludeFilters = [ComponentScan.Filter(type = FilterType.REGEX, pattern = [".*Test.*"])]
    )
    class ScanningConfiguration


}

package org.maiaframework.props

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.context.annotation.ImportCandidates
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner


class MaiaPropsWebAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withPropertyValues("maia.props.repo-type=IN_MEMORY")
        .withConfiguration(
            AutoConfigurations.of(
                MaiaPropsAutoConfiguration::class.java,
                MaiaPropsWebAutoConfiguration::class.java
            )
        )


    @Test
    fun `registers the props endpoint without component scanning`() {

        this.contextRunner.run { context ->
            assertThat(context.getBeansOfType(MaiaPropsEndpoint::class.java)).hasSize(1)
        }

    }


    @Test
    fun `is listed as an auto-configuration`() {

        val candidates = ImportCandidates.load(AutoConfiguration::class.java, javaClass.classLoader)

        assertThat(candidates).contains(MaiaPropsWebAutoConfiguration::class.java.name)

    }


}

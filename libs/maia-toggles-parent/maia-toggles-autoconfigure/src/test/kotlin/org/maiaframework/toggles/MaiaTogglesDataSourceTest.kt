package org.maiaframework.toggles

import com.hazelcast.core.HazelcastInstance
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.domain.search.AgGridSearchModel
import org.maiaframework.json.MaiaJsonAutoConfiguration
import org.maiaframework.problem.MaiaProblems
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.CannotGetJdbcConnectionException
import tools.jackson.databind.json.JsonMapper
import java.sql.SQLException
import java.util.UUID
import javax.sql.DataSource


class MaiaTogglesDataSourceTest {


    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(TwoDataSourcesConfiguration::class.java)
        .withConfiguration(AutoConfigurations.of(MaiaJsonAutoConfiguration::class.java, MaiaTogglesAutoConfiguration::class.java))


    @Test
    fun `the toggle DAO uses the data source annotated with MaiaTogglesDataSource`() {

        assertUsesTogglesDataSource(FeatureToggleDao::class.java) { it.count() }

    }


    @Test
    fun `the toggle history DAO uses the data source annotated with MaiaTogglesDataSource`() {

        assertUsesTogglesDataSource(FeatureToggleHistoryDao::class.java) { it.count() }

    }


    @Test
    fun `the toggle history blotter DAO uses the data source annotated with MaiaTogglesDataSource`() {

        val searchModel = JsonMapper.builder().findAndAddModules().build()
            .readValue("""{"startRow": 0, "endRow": 10, "filterModel": {}, "sortModel": []}""", AgGridSearchModel::class.java)

        assertUsesTogglesDataSource(FeatureToggleHistoryBlotterRowDtoDao::class.java) { it.count(UUID.randomUUID(), searchModel) }

    }


    private fun <DAO : Any> assertUsesTogglesDataSource(daoClass: Class<DAO>, query: (DAO) -> Unit) {

        this.contextRunner.run { context ->

            assertThat(context).hasNotFailed()

            assertThatThrownBy { query(context.getBean(daoClass)) }
                .isInstanceOf(CannotGetJdbcConnectionException::class.java)

            verify(atLeast = 1) { context.getBean("togglesDataSource", DataSource::class.java).connection }
            verify(exactly = 0) { context.getBean("applicationDataSource", DataSource::class.java).connection }

        }

    }


    @Configuration
    class TwoDataSourcesConfiguration {


        @Bean
        fun applicationDataSource(): DataSource = unreachableDataSource()


        @Bean
        @MaiaTogglesDataSource
        fun togglesDataSource(): DataSource = unreachableDataSource()


        @Bean
        fun hazelcastInstance(): HazelcastInstance = mockk(relaxed = true)


        @Bean
        fun jsonMapper(): JsonMapper = JsonMapper.builder().build()


        @Bean
        fun maiaProblems(): MaiaProblems = MaiaProblems { "https://example.com/problems/" }


        @Bean
        fun featureToggleProvider(): FeatureToggleProvider = FeatureToggleProvider()


        private fun unreachableDataSource(): DataSource {

            return mockk { every { connection } throws SQLException("no database in this test") }

        }


    }


}

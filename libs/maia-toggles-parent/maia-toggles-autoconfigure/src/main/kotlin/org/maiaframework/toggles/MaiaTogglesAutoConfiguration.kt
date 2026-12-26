package org.maiaframework.toggles

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.hazelcast.core.HazelcastInstance
import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.json.JsonFacade
import org.maiaframework.problem.MaiaProblems
import org.maiaframework.toggles.activation.ActivationStrategyRegistry
import org.maiaframework.toggles.activation.UsernameActivationStrategy
import org.maiaframework.toggles.hazelcast.HazelcastConfig
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import javax.sql.DataSource

@AutoConfiguration(
    after = [
        DataSourceAutoConfiguration::class,
        FlywayAutoConfiguration::class,
        JdbcTemplateAutoConfiguration::class
    ]
)
@Configuration
@ConditionalOnClass(TogglesImpl::class)
@EnableConfigurationProperties(MaiaTogglesProperties::class)
class MaiaTogglesAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun jacksonKotlinModule(): KotlinModule {

        return KotlinModule.Builder().build()

    }


    @Bean
    @ConditionalOnMissingBean
    fun jacksonJavaTimeModule(): JavaTimeModule {

        return JavaTimeModule()

    }


    @Bean
    fun featureToggleSerializer(): FeatureToggleSerializer {

        return FeatureToggleSerializer()

    }


    @Bean
    fun toggleHazelcastConfig(featureToggleSerializer: FeatureToggleSerializer): HazelcastConfig {

        return HazelcastConfig(featureToggleSerializer)

    }


    @Bean
    @ConditionalOnMissingBean
    fun activationStrategyRegistry(): ActivationStrategyRegistry {

        return ActivationStrategyRegistry()

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggleService(
        toggleRepo: FeatureToggleRepo,
        toggles: Toggles,
        toggleRegistry: ToggleRegistry
    ): ToggleService {

        return ToggleService(toggleRepo, toggles, toggleRegistry)

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggles(
        toggleRepo: FeatureToggleRepo,
        activationStrategyRegistry: ActivationStrategyRegistry
    ): Toggles {

        return TogglesImpl(toggleRepo, activationStrategyRegistry)

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggleRegistry(toggleProvider: FeatureToggleProvider): ToggleRegistry {

        return ToggleRegistry(toggleProvider)

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggleSyncer(featureToggleRepo: FeatureToggleRepo): ToggleSyncer {

        return ToggleSyncer(featureToggleRepo)

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggleBootstrap(
        toggleRegistry: ToggleRegistry,
        toggleSyncer: ToggleSyncer
    ): ToggleBootstrap {

        return ToggleBootstrap(toggleRegistry, toggleSyncer)

    }


    @Bean
    @ConditionalOnMissingBean(name = ["maiaTogglesUsernameActivation"])
    fun maiaTogglesUsernameActivationStrategy(): UsernameActivationStrategy {

        return UsernameActivationStrategy()

    }


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleUniqueLookups(
        featureToggleRepo: FeatureToggleRepo
    ): FeatureToggleFeatureNameLookup {

        return FeatureToggleUniqueLookups(featureToggleRepo)

    }


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleCrudService(
        featureToggleRepo: FeatureToggleRepo,
        featureNameLookup: FeatureToggleFeatureNameLookup,
        maiaProblems: MaiaProblems
    ): FeatureToggleCrudService {

        return FeatureToggleCrudService(featureToggleRepo, featureNameLookup, maiaProblems)

    }


    @Bean
    @ConditionalOnMissingBean
    fun toggleCrudService(
        featureToggleCrudService: FeatureToggleCrudService,
        activationStrategyRegistry: ActivationStrategyRegistry,
        maiaProblems: MaiaProblems
    ): ToggleCrudService {

        return ToggleCrudService(featureToggleCrudService, activationStrategyRegistry, maiaProblems)

    }


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleHistoryBlotterRowDtoSearchService(
        featureToggleHistoryBlotterRowDtoRepo: FeatureToggleHistoryBlotterRowDtoRepo
    ): FeatureToggleHistoryBlotterRowDtoSearchService {

        return FeatureToggleHistoryBlotterRowDtoSearchService(featureToggleHistoryBlotterRowDtoRepo)

    }


    @Configuration
    class TogglesRepoConfiguration() {


        @Bean
        @ConditionalOnMissingBean
        fun featureToggleRepo(
            featureToggleDao: FeatureToggleDao,
            hazelcastInstance: HazelcastInstance
        ): FeatureToggleRepo {

            return FeatureToggleRepo(featureToggleDao, hazelcastInstance)

        }


        @Bean
        @ConditionalOnMissingBean
        fun toggleHistoryDao(
            @MaiaTogglesDataSource toggleDataSourceProvider: ObjectProvider<DataSource>,
            dataSourceProvider: ObjectProvider<DataSource>,
            jsonFacade: JsonFacade,
            toggleJsonMapper: JsonMapper
        ): FeatureToggleHistoryDao {

            val jdbcOps = toggleJdbcOps(toggleDataSourceProvider, dataSourceProvider)
            return FeatureToggleHistoryDao(FeatureToggleHistoryEntityFieldConverter(), jdbcOps, jsonFacade, toggleJsonMapper)

        }


        @Bean
        @ConditionalOnMissingBean
        fun toggleDao(
            @MaiaTogglesDataSource toggleDataSourceProvider: ObjectProvider<DataSource>,
            dataSourceProvider: ObjectProvider<DataSource>,
            jsonFacade: JsonFacade,
            toggleJsonMapper: JsonMapper,
            toggleHistoryDao: FeatureToggleHistoryDao
        ): FeatureToggleDao {

            val jdbcOps = toggleJdbcOps(toggleDataSourceProvider, dataSourceProvider)
            return FeatureToggleDao(FeatureToggleEntityFieldConverter(), toggleHistoryDao, jdbcOps, jsonFacade, toggleJsonMapper)

        }


        @Bean
        @ConditionalOnMissingBean
        fun featureToggleHistoryBlotterRowDtoRepo(
            featureToggleHistoryBlotterRowDtoDao: FeatureToggleHistoryBlotterRowDtoDao
        ): FeatureToggleHistoryBlotterRowDtoRepo {

            return FeatureToggleHistoryBlotterRowDtoRepo(featureToggleHistoryBlotterRowDtoDao)

        }


        @Bean
        @ConditionalOnMissingBean
        fun featureToggleHistoryBlotterRowDtoDao(
            @MaiaTogglesDataSource toggleDataSourceProvider: ObjectProvider<DataSource>,
            dataSourceProvider: ObjectProvider<DataSource>,
            toggleJsonMapper: JsonMapper
        ): FeatureToggleHistoryBlotterRowDtoDao {

            val jdbcOps = toggleJdbcOps(toggleDataSourceProvider, dataSourceProvider)
            return FeatureToggleHistoryBlotterRowDtoDao(jdbcOps, toggleJsonMapper)

        }


        private fun toggleJdbcOps(
            togglesDataSourceProvider: ObjectProvider<DataSource>,
            dataSourceProvider: ObjectProvider<DataSource>
        ): JdbcOps {

            val dataSource = togglesDataSourceProvider.ifAvailable
                ?: dataSourceProvider.ifUnique
                ?: throw IllegalStateException("Expecting to find a DataSource.")

            val jdbcOps = NamedParameterJdbcTemplate(dataSource)
            return JdbcOps(jdbcOps)

        }


    }


}

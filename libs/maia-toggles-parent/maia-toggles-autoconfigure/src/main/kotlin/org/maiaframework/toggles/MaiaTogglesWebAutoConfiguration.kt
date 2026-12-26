package org.maiaframework.toggles

import org.maiaframework.toggles.activation.ActivationStrategyRegistry
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnClass(FeatureToggleEndpoint::class)
class MaiaTogglesWebAutoConfiguration {


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleEndpoint(
        toggleService: ToggleService,
        activationStrategyRegistry: ActivationStrategyRegistry
    ): FeatureToggleEndpoint {

        return FeatureToggleEndpoint(toggleService, activationStrategyRegistry)

    }


    @Bean
    @ConditionalOnMissingBean
    fun setFeatureToggleRequestDtoEndpoint(
        handler: SetFeatureToggleRequestDtoHandler
    ): SetFeatureToggleRequestDtoEndpoint {

        return SetFeatureToggleRequestDtoEndpoint(handler)

    }


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleCrudEndpoint(
        toggleCrudService: ToggleCrudService
    ): FeatureToggleCrudEndpoint {

        return FeatureToggleCrudEndpoint(toggleCrudService)

    }


    @Bean
    @ConditionalOnMissingBean
    fun featureToggleHistoryBlotterSearchEndpoint(
        searchService: FeatureToggleHistoryBlotterRowDtoSearchService
    ): FeatureToggleHistoryBlotterSearchEndpoint {

        return FeatureToggleHistoryBlotterSearchEndpoint(searchService)

    }


}

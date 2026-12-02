package org.maiaframework.amy.config

import jakarta.servlet.DispatcherType
import org.maiaframework.webapp.security.ReportingAccessDeniedHandler
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.AuthorizeHttpRequestsDsl
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher
import org.springframework.security.web.util.matcher.RegexRequestMatcher.regexMatcher


@Configuration
class AmySecurityConfiguration {


    private val passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()


    @Bean
    fun authenticationManager(userDetailsService: UserDetailsService): AuthenticationManager {

        val provider = DaoAuthenticationProvider(userDetailsService).apply {
            setPasswordEncoder(passwordEncoder)
        }

        return ProviderManager(listOf(provider))

    }


    @Bean
    fun passwordEncoder(): PasswordEncoder {

        return this.passwordEncoder

    }


    @Bean
    fun accessDeniedHandler(): ReportingAccessDeniedHandler {

        return ReportingAccessDeniedHandler()

    }


    @Bean
    fun authorizeHttpRequests(): AuthorizeHttpRequestsDsl.() -> Unit = {

        authorize(DispatcherTypeRequestMatcher(DispatcherType.FORWARD), permitAll)
        authorize(DispatcherTypeRequestMatcher(DispatcherType.ERROR), permitAll)
        authorize(regexMatcher("/"), permitAll)
        authorize(regexMatcher("/index.html"), permitAll)
        authorize(regexMatcher("/assets/.*"), permitAll)
        authorize(regexMatcher("/csrf"), permitAll)
        authorize(regexMatcher("/login"), permitAll)
        authorize(regexMatcher("/actuator/health.*"), permitAll)
        authorize(regexMatcher("/.*\\.css$"), permitAll)
        authorize(regexMatcher("/.*\\.ico$"), permitAll)
        authorize(regexMatcher("/.*\\.js$"), permitAll)
        authorize(regexMatcher("/.*\\.png$"), permitAll)
        authorize(regexMatcher("/.*\\.svg$"), permitAll)
        authorize(regexMatcher("/.*\\.woff.*$"), permitAll)
        authorize(regexMatcher(HttpMethod.GET, "/api/current_user"), permitAll)
        authorize(regexMatcher(HttpMethod.POST, "/api/login"), permitAll)
        // The hand-written project endpoints admit any signed-in user; the project access service decides per project.
        authorize(regexMatcher("/api/amy/.*"), authenticated)
        // Everything else under /api is a system admin screen: the generated search, history, detail and foreign-key
        // endpoints carry no authority of their own, so deny by default here.
        authorize(regexMatcher("/api/.*"), hasAuthority("AMY_SYSADMIN"))
        authorize(access = authenticated)

    }


}

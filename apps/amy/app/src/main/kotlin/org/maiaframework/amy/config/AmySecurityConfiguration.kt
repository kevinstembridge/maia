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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.DelegatingPasswordEncoder
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher
import org.springframework.security.web.util.matcher.RegexRequestMatcher.regexMatcher


@Configuration
class AmySecurityConfiguration {


    // New passwords use PBKDF2: bcrypt, the framework default, refuses anything over 72 bytes and amy accepts up to 128
    // characters. Existing bcrypt hashes still verify, because each stored hash names its own algorithm.
    private val passwordEncoder: PasswordEncoder = DelegatingPasswordEncoder(
        PBKDF2_ID,
        mapOf(
            PBKDF2_ID to Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
            "bcrypt" to BCryptPasswordEncoder()
        )
    )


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
        authorize(regexMatcher("/set-password"), permitAll)
        authorize(regexMatcher("/forgot-password"), permitAll)
        authorize(regexMatcher("/actuator/health.*"), permitAll)
        authorize(regexMatcher("/.*\\.css$"), permitAll)
        authorize(regexMatcher("/.*\\.ico$"), permitAll)
        authorize(regexMatcher("/.*\\.js$"), permitAll)
        authorize(regexMatcher("/.*\\.png$"), permitAll)
        authorize(regexMatcher("/.*\\.svg$"), permitAll)
        authorize(regexMatcher("/.*\\.woff.*$"), permitAll)
        authorize(regexMatcher(HttpMethod.GET, "/api/current_user"), permitAll)
        authorize(regexMatcher(HttpMethod.POST, "/api/login"), permitAll)
        // The only account endpoints open to anyone: check a link, set a password with it, and ask for a reset link. Both still need the CSRF
        // token like login does. Every other account endpoint is under /admin/ and needs the system admin authority.
        authorize(regexMatcher(HttpMethod.POST, "/api/amy/open/set-password(/check)?"), permitAll)
        authorize(regexMatcher(HttpMethod.POST, "/api/amy/open/forgot-password"), permitAll)
        authorize(regexMatcher("/api/amy/admin/.*"), hasAuthority("AMY_SYSADMIN"))
        // The hand-written project endpoints admit any signed-in user; the project access service decides per project.
        authorize(regexMatcher("/api/amy/.*"), authenticated)
        // Maia's operations API (properties, feature toggles). Each endpoint also checks its own authority, but the
        // generated-style catch-all below would otherwise turn away a user holding only a Maia authority, and an
        // endpoint without a check of its own must not be left open. So each area is gated by its authority here, and
        // anything else under the prefix needs at least one Maia authority.
        authorize(regexMatcher(HttpMethod.GET, "/api/ops/props(/.*)?"), hasAuthority("MAIA_PROPS_READ"))
        authorize(regexMatcher("/api/ops/props(/.*)?"), hasAuthority("MAIA_PROPS_WRITE"))
        // The library leaves "fetch for edit" without an authority check of its own; it feeds the edit form, so it needs write.
        authorize(regexMatcher(HttpMethod.GET, "/api/ops/toggles/feature-toggle/fetch-for-edit/.*"), hasAuthority("MAIA_TOGGLES_WRITE"))
        // The history grid searches and counts by POST, but only reads
        authorize(regexMatcher(HttpMethod.POST, "/api/ops/toggles/feature-toggle/[^/]+/history/(search|count)"), hasAuthority("MAIA_TOGGLES_READ"))
        authorize(regexMatcher(HttpMethod.GET, "/api/ops/toggles(/.*)?"), hasAuthority("MAIA_TOGGLES_READ"))
        authorize(regexMatcher("/api/ops/toggles(/.*)?"), hasAuthority("MAIA_TOGGLES_WRITE"))
        authorize(
            regexMatcher("/api/ops/.*"),
            hasAnyAuthority("MAIA_PROPS_READ", "MAIA_PROPS_WRITE", "MAIA_TOGGLES_READ", "MAIA_TOGGLES_WRITE")
        )
        // Everything else under /api is a system admin screen: the generated search, history, detail and foreign-key
        // endpoints carry no authority of their own, so deny by default here.
        authorize(regexMatcher("/api/.*"), hasAuthority("AMY_SYSADMIN"))
        authorize(access = authenticated)

    }



    private companion object {

        const val PBKDF2_ID = "pbkdf2@SpringSecurity_v5_8"

    }


}

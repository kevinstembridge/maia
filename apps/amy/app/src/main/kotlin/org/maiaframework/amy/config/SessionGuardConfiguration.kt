package org.maiaframework.amy.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.maiaframework.amy.account.UserSessions
import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextHolderFilter
import org.springframework.web.filter.OncePerRequestFilter


/**
 * Refuses a signed-in session that is no longer usable (its user was deactivated, or the user's sessions were ended):
 * the session is invalidated before security loads it, so the request is handled as signed out. It is part of the
 * security filter chain, so it runs in every request through the chain, including the black-box tests.
 */
@Configuration(proxyBeanMethods = false)
class SessionGuardConfiguration {


    @Bean
    fun sessionGuardCustomizer(userSessions: UserSessions): Customizer<HttpSecurity> = Customizer { http ->
        http.addFilterBefore(SessionGuardFilter(userSessions), SecurityContextHolderFilter::class.java)
    }


}


class SessionGuardFilter(private val userSessions: UserSessions) : OncePerRequestFilter() {


    // Only API calls matter, and static assets carry the session cookie too
    override fun shouldNotFilter(request: HttpServletRequest): Boolean = !request.requestURI.startsWith("/api/")


    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, filterChain: FilterChain) {

        val session = request.getSession(false)

        val context = session?.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY) as? SecurityContext
        val principal = context?.authentication?.principal as? MaiaUserDetails

        if (session != null && principal != null && !this.userSessions.isUsable(principal.userId, session.creationTime)) {
            session.invalidate()
        }

        filterChain.doFilter(request, response)

    }


}

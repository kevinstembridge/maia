package org.maiaframework.amy.config

import org.maiaframework.amy.jira.fake.FakeJiraServer
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile


/**
 * Active only under the `fake-jira` Spring profile. Starts a fake Jira inside the app, serving a year of generated
 * activity that ends today, so amy can be run by hand without a live Jira site or a token. `application-fake-jira.yml`
 * points `amy.jira.base-url` at it.
 *
 * An unknown Jira filter id resolves to everything in `LA`, so a project saved against a real Jira still works.
 *
 * The fake accepts whatever email and token amy is configured with, so a real `AMY_JIRA_TOKEN` left in the
 * environment is harmless: it is only ever sent to this loopback server.
 */
@Configuration(proxyBeanMethods = false)
@Profile("fake-jira")
class FakeJiraConfiguration {


    private val log = LoggerFactory.getLogger(FakeJiraConfiguration::class.java)


    @Bean(destroyMethod = "close")
    fun fakeJira(
        @Value("\${amy.fake-jira.port}") port: Int,
        @Value("\${amy.fake-jira.issue-count}") issueCount: Int,
        @Value("\${amy.jira.email}") email: String,
        @Value("\${amy.jira.token:}") token: String
    ): FakeJiraServer {

        val server = FakeJiraServer(
            site = FakeJiraSites.twelveMonths(issueCount = issueCount),
            email = email,
            token = token.ifBlank { FakeJiraServer.DEFAULT_TOKEN },
            port = port
        )

        // Projects set up against a real Jira keep that site's filter ids, which the fake has never heard of: let any
        // such filter mean "everything in LA" rather than failing the project with 'Filter changed'
        server.unknownFilterJql = "project = LA"

        log.warn("Running against a FAKE Jira at {} ({} generated issues over the last 12 months), not a real site", server.baseUrl, issueCount)

        return server

    }


}

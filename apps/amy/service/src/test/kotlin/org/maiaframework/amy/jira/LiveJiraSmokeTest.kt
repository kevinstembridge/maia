package org.maiaframework.amy.jira

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.maiaframework.http.HttpClientFacade
import org.maiaframework.json.JsonFacade
import tools.jackson.databind.json.JsonMapper


/**
 * Opt-in check against a real Jira Cloud site. Skipped by the default build; run it with
 *
 *     AMY_JIRA_BASE_URL=https://example.atlassian.net AMY_JIRA_EMAIL=you@example.com AMY_JIRA_TOKEN=... \
 *     ./gradlew :apps:amy:service:test --tests '*LiveJiraSmokeTest' -Pamy.jira.live=true
 *
 * Optionally set AMY_JIRA_PROJECT (default LA). Read-only.
 */
@EnabledIfSystemProperty(named = "amy.jira.live", matches = "true")
class LiveJiraSmokeTest {


    @Test
    fun `reads boards, a board's columns and its issues from the real site`() {

        val projectKey = System.getenv("AMY_JIRA_PROJECT") ?: "LA"
        val properties = JiraProperties(
            baseUrl = requireNotNull(System.getenv("AMY_JIRA_BASE_URL")) { "AMY_JIRA_BASE_URL is not set" },
            email = requireNotNull(System.getenv("AMY_JIRA_EMAIL")) { "AMY_JIRA_EMAIL is not set" },
            token = requireNotNull(System.getenv("AMY_JIRA_TOKEN")) { "AMY_JIRA_TOKEN is not set" }
        )
        val json = JsonFacade(JsonMapper.builder().build())
        val client = JiraClient(HttpClientFacade(json), json, properties)

        val board = client.boards(listOf(projectKey)).first()
        val configuration = client.boardConfiguration(board.id)
        val boardIssues = client.boardIssues(board.id)
        val history = client.statusHistory(boardIssues.take(20).map { it.id })

        assertThat(configuration.columns).isNotEmpty()
        assertThat(boardIssues).isNotEmpty()
        assertThat(history).isNotNull()

    }


}

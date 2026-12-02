package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.jira.JiraProperties
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import java.nio.file.Path


/**
 * The chart-data measurement against a real Jira Cloud site, to show the load budget (under 30 s and 5 MB compressed
 * for 5,000 issues) with evidence. Opt-in: with the live switch or the environment missing it is skipped and the default
 * build never runs it. Run it with
 *
 *     AMY_JIRA_BASE_URL=https://example.atlassian.net AMY_JIRA_EMAIL=you@example.com AMY_JIRA_TOKEN=... AMY_JIRA_PROJECT=ABC \
 *     ./gradlew :apps:amy:app:measureLiveChartData -Pamy.jira.live=true
 *
 * AMY_JIRA_PROJECT is the project key (default LA); AMY_JIRA_BOARD_ID optionally names the board (default: the project's
 * first board). Read-only against Jira. It writes numbers only to `build/measurements/chart-data-live.json`: never issue
 * titles, project names, the token or the email address.
 */
@Tag("live-measurement")
@EnabledIfSystemProperty(named = "amy.jira.live", matches = "true")
@EnabledIfEnvironmentVariable(named = "AMY_JIRA_BASE_URL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "AMY_JIRA_EMAIL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "AMY_JIRA_TOKEN", matches = ".+")
@Import(LiveChartDataMeasurementTest.RealSite::class)
class LiveChartDataMeasurementTest : AbstractChartDataMeasurementTest() {


    /** Points amy at the real site instead of the fake that [AbstractBlackBoxTest] wires in. */
    @TestConfiguration
    class RealSite {

        @Bean
        @Primary
        fun realJiraProperties(): JiraProperties = JiraProperties(
            baseUrl = requireNotNull(System.getenv("AMY_JIRA_BASE_URL")),
            email = requireNotNull(System.getenv("AMY_JIRA_EMAIL")),
            token = requireNotNull(System.getenv("AMY_JIRA_TOKEN"))
        )

    }


    @Autowired
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo


    @Autowired
    private lateinit var jira: JiraClient


    private val projectKey = System.getenv("AMY_JIRA_PROJECT") ?: "LA"


    @BeforeAll
    fun allowTheProject() {

        if (allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == projectKey }) {
            allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = projectKey))
        }

    }


    @Test
    fun `chart data for the real project is measured against the payload and time budget`() {

        val boardId = System.getenv("AMY_JIRA_BOARD_ID")?.toLongOrNull() ?: jira.boards(listOf(projectKey)).first().id
        val columns = jira.boardConfiguration(boardId).columns.map { it.name }
        val startColumn = columns.getOrElse(1) { columns.first() }
        val doneColumn = columns.last()

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val projectId = createProject(session, projectKey, boardId, startColumn, doneColumn)

        // Run 1 is cold; the rest are the steady state of a refresh. The number of Jira calls is not visible from here.
        val runs = (1..RUNS).map { measure(session, projectId, it) }
        record(Path.of("build/measurements/chart-data-live.json"), runs)

        assertThat(runs.first().issues).`as`("issues read from the real project").isPositive()

    }


    companion object {

        const val RUNS = 3

    }


}

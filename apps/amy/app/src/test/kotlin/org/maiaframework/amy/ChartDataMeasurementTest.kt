package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession
import java.nio.file.Path


/**
 * Measures the chart-data endpoint against a generated 5,000-issue Jira project and checks it against the budget:
 * a first load under 30 seconds and a payload under 5 MB compressed (ADR-0009). Not part of the default build:
 * run `./gradlew :apps:amy:app:measureChartData`. The numbers are written to `build/measurements/chart-data.json`.
 *
 * The fake Jira is on loopback, so the "backend time" is amy's own cost (paging, parsing, deriving, serializing)
 * plus the fake's, with no network latency. The scenario with a delay per Jira call adds a latency of that size to every
 * call, to show how the real Jira's response time would stack up, since amy's calls are sequential.
 */
@Tag("measurement")
class ChartDataMeasurementTest : AbstractChartDataMeasurementTest() {


    @Autowired
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo


    private lateinit var session: MockHttpSession


    private lateinit var projectId: String


    @BeforeAll
    fun createProjectOnTheLargeSite() {

        fakeJira.site = FakeJiraSites.large(ISSUES)

        if (allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }

        session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        projectId = createProject(session, "LA", boardId = 1, startColumn = "In Progress", doneColumn = "Done")

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.responseDelayMillis = 0
        fakeJira.site = FakeJiraSites.la()

    }


    @Test
    fun `chart data for 5000 issues is inside the payload and time budget`() {

        // Run 1 is cold (JIT warm-up, first connections); the rest are the steady state a user would see on a refresh
        val runs = (1..RUNS).map { measureRun(it, delayMillis = 0) }
        val steady = runs.drop(1)

        // The same pull with a latency on every Jira call, to see what a real Jira's response time adds
        val withLatency = measureRun(RUNS + 1, delayMillis = SIMULATED_JIRA_LATENCY_MILLIS)

        val first = runs.first()
        record(Path.of("build/measurements/chart-data.json"), runs, listOf(withLatency))
        assertThat(first.issues).isEqualTo(ISSUES)

        // The budget is for a first load, so the cold run counts
        assertThat(first.compressedBytes).`as`("compressed payload").isLessThan(BUDGET_BYTES)
        assertThat(first.millis).`as`("first load, no Jira latency").isLessThan(BUDGET_MILLIS)
        assertThat(withLatency.millis).`as`("first load with ${SIMULATED_JIRA_LATENCY_MILLIS} ms per Jira call").isLessThan(BUDGET_MILLIS)
        // The response differs between runs only by its fetch time, so the size is steady to within a few bytes
        assertThat(steady.maxOf { it.compressedBytes } - steady.minOf { it.compressedBytes }).isLessThan(first.compressedBytes / 100)

    }


    private fun measureRun(run: Int, delayMillis: Long): Measurement {

        fakeJira.responseDelayMillis = delayMillis

        return measure(session, projectId, run, delayMillis) { fakeJira.requests.size }

    }


    companion object {

        const val ISSUES = 5_000

        const val RUNS = 4

        const val SIMULATED_JIRA_LATENCY_MILLIS = 150L

    }


}

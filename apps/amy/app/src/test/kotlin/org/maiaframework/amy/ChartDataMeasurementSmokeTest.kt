package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.springframework.beans.factory.annotation.Autowired
import java.nio.file.Path


/**
 * Runs the measurement code of [ChartDataMeasurementTest] and [LiveChartDataMeasurementTest] against a small generated
 * site, so it stays working in the normal build. Asserts that the numbers are recorded and agree with the data served,
 * not what they are.
 */
class ChartDataMeasurementSmokeTest : AbstractChartDataMeasurementTest() {



    @BeforeAll
    fun useASmallGeneratedSite() {

        fakeJira.site = FakeJiraSites.large(ISSUES)


    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @Test
    fun `records numbers that agree with the data served`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        // A project with no filter is scoped by its board, which leaves out issues the board does not show; the generated
        // site's own filter (all of project LA) scopes the whole site
        val projectId = createProject(session, boardId = 1, triageColumn = "Triage", backlogColumns = listOf("Feature Backlog", "Tech Backlog"), doneColumn = "Done", jiraFilterId = "10003")

        val runs = (1..2).map { measure(session, projectId, it) { fakeJira.requests.size } }
        val recorded = record(Path.of("build/measurements/chart-data-smoke.json"), runs)

        runs.forEach {
            assertThat(it.issues).isEqualTo(ISSUES)
            assertThat(it.compressedBytes).isPositive().isLessThan(it.rawBytes)
            assertThat(it.jiraCalls).isPositive()
        }

        val json = tools.jackson.databind.json.JsonMapper.builder().build().readTree(recorded.json)
        assertThat(json.path("issues").asInt()).isEqualTo(ISSUES)
        assertThat(json.path("rawBytes").asLong()).isEqualTo(runs.first().rawBytes)
        assertThat(json.path("compressedBytes").asLong()).isLessThan(json.path("rawBytes").asLong())
        assertThat(json.path("coldBackendMillis").isNumber).isTrue()
        assertThat(json.path("warmBackendMillis").isNumber).isTrue()
        assertThat(json.path("jiraCalls").asInt()).isPositive()
        assertThat(json.path("within30Seconds").isBoolean).isTrue()
        assertThat(json.path("within5MBCompressed").isBoolean).isTrue()
        assertThat(recorded.file).exists()

    }


    companion object {

        const val ISSUES = 300

    }


}

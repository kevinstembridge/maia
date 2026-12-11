package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper


/**
 * Chart data on the fake Jira's `LT` board (Triage, Feature Backlog, Tech Backlog, In Progress, In Review, Parking
 * [no statuses], Done): how the roles decide each issue's backlog, started and done moments, and what a changed board does.
 */
class ChartDataRolesBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    private lateinit var session: MockHttpSession


    @BeforeAll
    fun useTheLeadTimeSite() {

        fakeJira.site = FakeJiraSites.leadTime()
        session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @Test
    fun `the data names the roles and carries each issue's backlog, started and done moments`() {

        val data = chartData(createProject("LT roles"))

        assertThat(data.path("triageColumn").asString()).isEqualTo("Triage")
        assertThat(data.path("backlogColumns").toList().map { it.asString() }).containsExactly("Feature Backlog", "Tech Backlog")
        assertThat(data.path("missingBacklogColumns").size()).isZero()
        assertThat(data.path("doneColumn").asString()).isEqualTo("Done")

        // Entered a Backlog column, then Started, then Done
        issue(data, "LT-1").apply {
            assertThat(path("enteredBacklogAt").asString()).isEqualTo("2026-06-03T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-07T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-12T09:00:00Z")
        }

        // The other, parallel Backlog column counts the same
        assertThat(issue(data, "LT-2").path("enteredBacklogAt").asString()).isEqualTo("2026-06-03T09:00:00Z")

        // Never in a Backlog column: no backlog moment, and Cycle time still starts where work began
        issue(data, "LT-3").apply {
            assertThat(path("enteredBacklogAt").isNull).isTrue()
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-05T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-08T09:00:00Z")
        }

        // Skipped every Started column: Cycle time starts at Done
        issue(data, "LT-4").apply {
            assertThat(path("enteredBacklogAt").asString()).isEqualTo("2026-06-05T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-11T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-11T09:00:00Z")
        }

        // Reopened and finished again: the first start, the most recent Done
        issue(data, "LT-5").apply {
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-13T09:00:00Z")
        }

        // Waiting in a Backlog column, and still in Triage: not started, not done
        issue(data, "LT-6").apply {
            assertThat(path("enteredBacklogAt").asString()).isEqualTo("2026-06-08T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").isNull).isTrue()
            assertThat(path("enteredDoneAt").isNull).isTrue()
        }
        issue(data, "LT-7").apply {
            assertThat(path("enteredBacklogAt").isNull).isTrue()
            assertThat(path("enteredStartedOrDoneAt").isNull).isTrue()
        }

    }


    @Test
    fun `chart data gives the Lead time start moment and finish of each finished issue`() {

        val data = chartData(createProject("LT lead time"))

        // Lead time starts at the first entry into any Backlog column, or where Cycle time starts when there was none, and
        // ends at the most recent entry into Done. Expected: key to (start, end)
        val expected = mapOf(
            "LT-1" to ("2026-06-03T09:00:00Z" to "2026-06-12T09:00:00Z"),  // entered a Backlog column
            "LT-2" to ("2026-06-03T09:00:00Z" to "2026-06-09T09:00:00Z"),  // the other, parallel Backlog column
            "LT-3" to ("2026-06-05T09:00:00Z" to "2026-06-08T09:00:00Z"),  // never in a Backlog column: starts at In Progress
            "LT-4" to ("2026-06-05T09:00:00Z" to "2026-06-11T09:00:00Z"),  // skipped every Started column
            "LT-5" to ("2026-06-02T09:00:00Z" to "2026-06-13T09:00:00Z"),  // reopened: first backlog entry, latest Done
        )

        expected.forEach { (key, moments) ->
            val issue = issue(data, key)
            val backlog = issue.path("enteredBacklogAt").takeUnless { it.isNull || it.isMissingNode }?.asString()
            val started = issue.path("enteredStartedOrDoneAt").asString()
            assertThat(backlog ?: started).`as`("$key lead time start").isEqualTo(moments.first)
            assertThat(issue.path("enteredDoneAt").asString()).`as`("$key lead time end").isEqualTo(moments.second)
        }

        // Not finished, so not on the Lead Time chart
        assertThat(issue(data, "LT-6").path("enteredDoneAt").isNull).isTrue()
        assertThat(issue(data, "LT-7").path("enteredDoneAt").isNull).isTrue()

    }


    @Test
    fun `the data carries the project's waiting-column marks and a reopened issue's visits, with no raw transitions`() {

        val project = createProject("LT waiting", waiting = listOf("In Review"))
        val response = send("GET", "/api/amy/projects/$project/chart-data", session).response.contentAsString
        val data = mapper.readTree(response)

        assertThat(data.path("version").asInt()).isEqualTo(6)
        assertThat(data.path("waitingColumns").toList().map { it.asString() }).containsExactly("In Review")
        assertThat(response).doesNotContain("\"transitions\"", "fromStatusId", "toStatusId")

        // Reopened after Done: Triage, Feature Backlog, In Progress, Done, In Progress, Done
        val visits = issue(data, "LT-5").path("columnVisits").toList().map {
            it.path("column").asString() + " " + it.path("enteredAt").asString() + ".." + (it.path("leftAt").takeUnless { left -> left.isNull }?.asString() ?: "")
        }
        assertThat(visits).hasSize(6)
        assertThat(visits.first()).startsWith("Triage ")
        assertThat(visits.drop(2)).containsExactly(
            "In Progress 2026-06-04T09:00:00Z..2026-06-07T09:00:00Z",
            "Done 2026-06-07T09:00:00Z..2026-06-09T09:00:00Z",
            "In Progress 2026-06-09T09:00:00Z..2026-06-13T09:00:00Z",
            "Done 2026-06-13T09:00:00Z.."
        )

    }


    @Test
    fun `a Backlog column the board lost leaves the other charts' data in place and is reported`() {

        val project = createProject("LT lost backlog")
        jdbcTemplate.update("update amy.amy_project set backlog_columns = '{Feature Backlog,Gone From Jira}' where id = ?::uuid", project)

        val data = chartData(project)

        assertThat(data.path("backlogColumns").toList().map { it.asString() }).containsExactly("Feature Backlog")
        assertThat(data.path("missingBacklogColumns").toList().map { it.asString() }).containsExactly("Gone From Jira")
        assertThat(issue(data, "LT-1").path("enteredDoneAt").asString()).isEqualTo("2026-06-12T09:00:00Z")

    }


    @Test
    fun `a board that lost every Backlog column still serves chart data and names them all`() {

        val project = createProject("LT no backlog left")
        jdbcTemplate.update("update amy.amy_project set backlog_columns = '{Gone One,Gone Two}' where id = ?::uuid", project)

        val data = chartData(project)

        assertThat(data.path("backlogColumns").size()).isZero()
        assertThat(data.path("missingBacklogColumns").toList().map { it.asString() }).containsExactly("Gone One", "Gone Two")
        assertThat(issue(data, "LT-1").path("enteredDoneAt").asString()).isEqualTo("2026-06-12T09:00:00Z")

    }


    @Test
    fun `a lost Done column says the board changed`() {

        val project = createProject("LT lost done")
        jdbcTemplate.update("update amy.amy_project set done_column = 'Renamed' where id = ?::uuid", project)

        val result = send("GET", "/api/amy/projects/$project/chart-data", session)

        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("board's columns have changed").contains("re-pick the Triage, Backlog and Done columns")

    }


    @Test
    fun `a lost Triage column or a column added after Done says the board changed`() {

        val lostTriage = createProject("LT lost triage")
        jdbcTemplate.update("update amy.amy_project set triage_column = 'Renamed' where id = ?::uuid", lostTriage)
        val result = send("GET", "/api/amy/projects/$lostTriage/chart-data", session)
        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("board's columns have changed").contains("re-pick")

        val afterDone = createProject("LT after done")
        val original = fakeJira.site
        fakeJira.site = original.copy(boards = original.boards.map {
            if (it.id == 3L) it.copy(columns = it.columns + org.maiaframework.amy.jira.fake.FakeColumn("Released", listOf("40001"))) else it
        })
        try {
            assertThat(send("GET", "/api/amy/projects/$afterDone/chart-data", session)).hasStatus(409)
        } finally {
            fakeJira.site = original
        }

    }


    private fun createProject(name: String, waiting: List<String> = emptyList()): String {

        val waitingJson = waiting.joinToString(",", "[", "]") { "\"$it\"" }
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraFilterId":"40001","boardId":3,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done","waitingColumns":$waitingJson}"""
        )
        assertThat(result).hasStatus(201)

        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun chartData(id: String): JsonNode {

        val result = send("GET", "/api/amy/projects/$id/chart-data", session)
        assertThat(result).hasStatusOk()

        return mapper.readTree(result.response.contentAsString)

    }


    private fun issue(data: JsonNode, key: String): JsonNode {

        return data.path("issues").firstOrNull { it.path("key").asString() == key } ?: error("No issue $key in the response")

    }


}

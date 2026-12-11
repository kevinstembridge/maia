package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeFilter
import org.maiaframework.amy.jira.fake.FakeJiraServer
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpSession
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.concurrent.Callable
import java.util.concurrent.Executors


/**
 * The chart-data endpoint against the fake Jira's edge-case board (columns Triage, To Do, Doing, Review [In Review and QA],
 * Done; Triage = Triage, Backlog = To Do, Done = Done, so Doing and Review are Started). Stage derivation is tested here, through the endpoint, not as separate units.
 */
class ChartDataBlackBoxTest : AbstractBlackBoxTest() {



    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    private lateinit var session: MockHttpSession


    private lateinit var projectId: String


    @BeforeAll
    fun createProjectOnTheEdgeBoard() {

        fakeJira.site = FakeJiraSites.edgeCases().copy(
            filters = listOf(
                FakeFilter(EDGE_FILTER, "Edge scope", "Ada Lovelace", EDGE_SCOPE),
                FakeFilter(TASKS_FILTER, "Tasks", "Ada Lovelace", "issuetype = Task")
            )
        )

        session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        projectId = createProject("Edge project", EDGE_FILTER)

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @AfterEach
    fun resetFake() {

        fakeJira.clearScripts()
        fakeJira.responseDelayMillis = 0

    }


    @Test
    fun `each issue's column and first-entry times are derived from the board`() {

        val data = chartData(projectId)

        assertThat(data.path("version").asInt()).isEqualTo(6)
        // Only dated releases come through, earliest first; the version with no date does not
        val releases = mutableListOf<String>()
        data.path("releases").forEach { releases.add(it.path("name").asString() + " " + it.path("releaseDate").asString()) }
        assertThat(releases).containsExactly("0.9 2026-04-20", "1.0 2026-06-05", "1.1 2026-06-10")
        assertThat(data.path("triageColumn").asString()).isEqualTo("Triage")
        assertThat(data.path("backlogColumns").toList().map { it.asString() }).containsExactly("To Do")
        assertThat(data.path("missingBacklogColumns").size()).isZero()
        assertThat(data.has("startColumn")).isFalse()
        assertThat(data.path("doneColumn").asString()).isEqualTo("Done")
        assertThat(names(data.path("columns"))).containsExactly("Triage", "To Do", "Doing", "Review", "Done")

        // Reopened: back in Doing after Done; the age counts from the first-ever entry into Doing
        issue(data, "EDG-1").apply {
            assertThat(path("column").asString()).isEqualTo("Doing")
            assertThat(path("enteredCurrentColumnAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredDoneAt").isNull).isTrue()
        }

        // Skipped in progress: straight to Done, so Started-or-Done and Done are the same moment
        issue(data, "EDG-2").apply {
            assertThat(path("column").asString()).isEqualTo("Done")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
        }

        // A column holding several statuses: In Review then QA. Moving between them does not change the entry time
        issue(data, "EDG-3").apply {
            assertThat(path("column").asString()).isEqualTo("Review")
            assertThat(path("enteredCurrentColumnAt").asString()).isEqualTo("2026-06-05T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-03T09:00:00Z")
        }

        // Its early transitions are beyond the capped changelog, but the bulk history still has them
        issue(data, "EDG-5").apply {
            assertThat(path("column").asString()).isEqualTo("Review")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
        }

        issue(data, "EDG-7").apply {
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-07T09:00:00Z")
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
        }

    }


    @Test
    fun `each issue lists its column visits in order, and a visit still open has no left time`() {

        val data = chartData(projectId)

        // Reopened: To Do, Doing, Done, then Doing again and still there
        assertThat(visits(data, "EDG-1")).containsExactly(
            "To Do 2026-06-01T09:00:00Z..2026-06-02T09:00:00Z",
            "Doing 2026-06-02T09:00:00Z..2026-06-06T09:00:00Z",
            "Done 2026-06-06T09:00:00Z..2026-06-10T09:00:00Z",
            "Doing 2026-06-10T09:00:00Z.."
        )

        // Straight to Done
        assertThat(visits(data, "EDG-2")).containsExactly(
            "To Do 2026-06-01T09:00:00Z..2026-06-04T09:00:00Z",
            "Done 2026-06-04T09:00:00Z.."
        )

        // Bouncing between To Do and Done: every visit is listed, not just the first
        assertThat(visits(data, "EDG-9")).containsExactly(
            "To Do 2026-06-01T09:00:00Z..2026-06-03T09:00:00Z",
            "Done 2026-06-03T09:00:00Z..2026-06-05T09:00:00Z",
            "To Do 2026-06-05T09:00:00Z..2026-06-09T09:00:00Z",
            "Done 2026-06-09T09:00:00Z.."
        )

        // Moving between the statuses of one column (In Review then QA) is a single visit to it
        assertThat(visits(data, "EDG-3")).containsExactly(
            "To Do 2026-06-01T09:00:00Z..2026-06-03T09:00:00Z",
            "Doing 2026-06-03T09:00:00Z..2026-06-05T09:00:00Z",
            "Review 2026-06-05T09:00:00Z.."
        )

        // A status mapped to no column is no visit: the last visit just ends when the issue moves into it
        assertThat(visits(data, "EDG-4")).containsExactly(
            "To Do 2026-06-01T09:00:00Z..2026-06-03T09:00:00Z",
            "Doing 2026-06-03T09:00:00Z..2026-06-05T09:00:00Z"
        )

    }


    @Test
    fun `a project that marked no waiting columns carries an empty list`() {

        val data = chartData(projectId)

        assertThat(data.path("waitingColumns").isArray).isTrue()
        assertThat(data.path("waitingColumns").size()).isZero()

    }


    @Test
    fun `each issue carries the timestamp Jira created it at`() {

        val data = chartData(projectId)

        // The Correctness chart dates bugs by this; the fake site creates every EDG issue at the same moment
        listOf("EDG-1", "EDG-3", "EDG-9", "EDG-10").forEach {
            assertThat(issue(data, it).path("createdAt").asString()).isEqualTo("2026-06-01T09:00:00Z")
        }

    }


    @Test
    fun `a finished issue's Cycle time starts at its first entry into a Started column or Done, and ends at its latest Done`() {

        val data = chartData(projectId)

        // Straight from To Do to Done: the clock starts at Done, so it is still a finished issue
        issue(data, "EDG-2").apply {
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
        }

        // Finished, reopened and finished again: from the first entry into Doing to the latest finish
        issue(data, "EDG-8").apply {
            assertThat(path("enteredStartedOrDoneAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-12T09:00:00Z")
        }

        // Straight to Done, sent back to To Do, straight to Done again: the latest finish, whatever the number of finishes
        assertThat(issue(data, "EDG-9").path("enteredDoneAt").asString()).isEqualTo("2026-06-09T09:00:00Z")

        // Finished, but the board filter hides it
        issue(data, "EDG-10").apply {
            assertThat(path("onBoard").asBoolean()).isFalse()
            assertThat(path("enteredDoneAt").asString()).isEqualTo("2026-06-11T09:00:00Z")
        }

        // Reopened and open again: not in Done now, so there is no Done entry
        assertThat(issue(data, "EDG-1").path("enteredDoneAt").isNull).isTrue()

        // The Start column's by-products are gone from the data
        assertThat(issue(data, "EDG-2").has("everInProgress")).isFalse()
        assertThat(data.has("neverInProgressCount")).isFalse()

    }


    @Test
    fun `a status mapped to no column is counted and not placed in a column`() {

        val data = chartData(projectId)

        issue(data, "EDG-4").apply {
            assertThat(path("column").isNull).isTrue()
            assertThat(path("enteredCurrentColumnAt").isNull).isTrue()
        }
        assertThat(data.path("unmappedIssueCount").asInt()).isEqualTo(1)

    }


    @Test
    fun `issues the board filter drops are returned flagged, and the raw history is not in the response`() {

        val response = send("GET", "/api/amy/projects/$projectId/chart-data", session).response.contentAsString
        val data = mapper.readTree(response)

        assertThat(issue(data, "EDG-6").path("onBoard").asBoolean()).isFalse()
        assertThat(issue(data, "EDG-1").path("onBoard").asBoolean()).isTrue()
        assertThat(data.path("excludedByBoardCount").asInt()).isGreaterThanOrEqualTo(1)

        assertThat(issue(data, "EDG-1").path("url").asString()).endsWith("/browse/EDG-1")
        assertThat(response).doesNotContain("\"transitions\"", "fromStatusId", "toStatusId")

    }


    @Test
    fun `issues outside the project's filter scope are never returned`() {

        val tasks = fakeJira.site.issues.filter { it.issueType == "Task" }.map { it.key }
        val narrow = createProject("Tasks only", TASKS_FILTER)

        val keys = mutableListOf<String>()
        chartData(narrow).path("issues").forEach { keys.add(it.path("key").asString()) }

        assertThat(keys).containsExactlyInAnyOrderElementsOf(tasks)
        assertThat(keys.size).isLessThan(fakeJira.site.issues.size)

    }


    @Test
    fun `a project with no filter is scoped by its board alone`() {

        val boardOnly = createProject("Board only", null)

        val data = chartData(boardOnly)

        assertThat(data.path("excludedByBoardCount").asInt()).isZero()
        assertThat(data.path("issues").size()).isGreaterThan(0)

    }


    @Test
    fun `an edit to the filter in Jira shows on the next pull`() {

        val followed = createProject("Follows the filter", TASKS_FILTER)
        val before = chartData(followed).path("issues").size()
        val original = fakeJira.site

        fakeJira.site = original.copy(filters = original.filters.map { if (it.id == TASKS_FILTER) it.copy(jql = EDGE_SCOPE) else it })
        try {
            assertThat(chartData(followed).path("issues").size()).isGreaterThan(before)
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `a filter that is deleted or unshared in Jira says the filter changed`() {

        val doomed = createProject("Doomed filter", TASKS_FILTER)
        val original = fakeJira.site

        fakeJira.site = original.copy(filters = original.filters.filter { it.id != TASKS_FILTER })
        try {
            val result = send("GET", "/api/amy/projects/$doomed/chart-data", session)

            assertThat(result).hasStatus(409)
            assertThat(result.response.contentAsString).contains("filter").contains("re-pick")
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `re-picking a filter after the old one disappeared brings the charts back, with no fallback in between`() {

        val stranded = createProject("Stranded", TASKS_FILTER)
        val original = fakeJira.site

        fakeJira.site = original.copy(filters = original.filters.filter { it.id != TASKS_FILTER })
        try {
            assertThat(send("GET", "/api/amy/projects/$stranded/chart-data", session)).hasStatus(409)
            // Still conflicting on the next pull: amy never falls back to the board or a stored copy
            assertThat(send("GET", "/api/amy/projects/$stranded/chart-data", session)).hasStatus(409)

            val repick = send(
                "PUT", "/api/amy/projects/$stranded", session,
                """{"name":"Stranded","jiraFilterId":"$EDGE_FILTER","boardId":2,"triageColumn":"Triage","backlogColumns":["To Do"],"doneColumn":"Done"}"""
            )
            assertThat(repick).hasStatusOk()

            assertThat(chartData(stranded).path("issues").size()).isGreaterThan(0)
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `a Triage or Done column that is gone from the board says the board changed`() {

        val changed = createProject("Will change", EDGE_FILTER)
        jdbcTemplate.update("update amy.amy_project set done_column = 'Renamed in Jira' where id = ?::uuid", changed)

        val result = send("GET", "/api/amy/projects/$changed/chart-data", session)

        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("board's columns have changed").contains("re-pick")

    }


    @Test
    fun `a column with statuses added after Done says the board changed`() {

        val changed = createProject("Column after Done", EDGE_FILTER)
        val original = fakeJira.site
        fakeJira.site = original.copy(boards = original.boards.map { board ->
            if (board.id == 2L) board.copy(columns = board.columns + org.maiaframework.amy.jira.fake.FakeColumn("Released", listOf("20006"))) else board
        })
        try {
            val result = send("GET", "/api/amy/projects/$changed/chart-data", session)

            assertThat(result).hasStatus(409)
            assertThat(result.response.contentAsString).contains("board's columns have changed").contains("Triage, Backlog and Done")
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `a Jira credential failure gives the single clear error`() {

        fakeJira.script("/rest/agile/1.0/board/2/configuration", ScriptedResponse(401, body = "{}"))

        val result = send("GET", "/api/amy/projects/$projectId/chart-data", session)

        assertThat(result).hasStatus(502)
        assertThat(result.response.contentAsString).contains("can't sign in to Jira").doesNotContain(FakeJiraServer.DEFAULT_TOKEN)

    }


    @Test
    fun `an unknown project is not found`() {

        assertThat(send("GET", "/api/amy/projects/${java.util.UUID.randomUUID()}/chart-data", session)).hasStatus(404)

    }


    @Test
    fun `simultaneous requests for one project share a single Jira fetch and a later request fetches again`() {

        val searches = { fakeJira.requestsTo("/rest/api/3/search/jql").size }
        val before = searches()

        fakeJira.responseDelayMillis = 600
        val pool = Executors.newFixedThreadPool(2)
        try {
            val calls = List(2) {
                pool.submit(Callable { send("GET", "/api/amy/projects/$projectId/chart-data", session).response.status })
            }
            assertThat(calls.map { it.get() }).containsOnly(200)
        } finally {
            pool.shutdown()
        }
        assertThat(searches() - before).isEqualTo(1)

        fakeJira.responseDelayMillis = 0
        assertThat(send("GET", "/api/amy/projects/$projectId/chart-data", session)).hasStatusOk()
        assertThat(searches() - before).isEqualTo(2)

    }


    @Test
    fun `a user with no group linked to the project is told it does not exist`() {

        val viewer = org.maiaframework.amy.user.UserEntity.newInstance(
            authorities = listOf(org.maiaframework.domain.auth.Authority("AMY_PROJECT_VIEW")),
            emailAddress = org.maiaframework.domain.contact.EmailAddress("chart-viewer@amy.test"),
            encryptedPassword = passwordEncoder.encode("a-viewer-password-123"),
            name = "Chart viewer",
            state = org.maiaframework.amy.user.UserState.ACTIVE
        )
        userRepo.insert(viewer)

        val viewerSession = signedIn("chart-viewer@amy.test", "a-viewer-password-123")

        assertThat(send("GET", "/api/amy/projects/$projectId/chart-data", viewerSession)).hasStatus(404)

    }


    @Autowired
    private lateinit var userRepo: org.maiaframework.amy.user.UserRepo


    @Autowired
    private lateinit var passwordEncoder: org.springframework.security.crypto.password.PasswordEncoder


    private fun createProject(name: String, filterId: String?): String {

        val filterJson = filterId?.let { "\"$it\"" } ?: "null"
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraFilterId":$filterJson,"boardId":2,"triageColumn":"Triage","backlogColumns":["To Do"],"doneColumn":"Done"}"""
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

        var found: JsonNode? = null
        data.path("issues").forEach { if (it.path("key").asString() == key) found = it }

        return found ?: error("No issue $key in the response")

    }


    private fun visits(data: JsonNode, key: String): List<String> =
        issue(data, key).path("columnVisits").toList().map {
            it.path("column").asString() + " " + it.path("enteredAt").asString() + ".." + (it.path("leftAt").takeUnless { left -> left.isNull }?.asString() ?: "")
        }


    private fun names(columns: JsonNode): List<String> {

        val out = mutableListOf<String>()
        columns.forEach { out.add(it.path("name").asString()) }

        return out

    }


    private companion object {

        /** The edge-case site's two Jira projects: a project's scope is its filter's JQL, and the board then drops some of those issues. */
        const val EDGE_SCOPE = "project in (EDG, LA)"

        const val EDGE_FILTER = "20001"

        const val TASKS_FILTER = "20002"

    }


}

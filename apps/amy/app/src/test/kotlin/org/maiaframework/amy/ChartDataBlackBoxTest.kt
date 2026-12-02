package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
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
 * The chart-data endpoint against the fake Jira's edge-case board (columns To Do, Doing, Review [In Review and QA],
 * Done; Start = Doing, Done = Done). Stage derivation is tested here, through the endpoint, not as separate units.
 */
class ChartDataBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    private lateinit var session: MockHttpSession


    private lateinit var projectId: String


    @BeforeAll
    fun createProjectOnTheEdgeBoard() {

        fakeJira.site = FakeJiraSites.edgeCases()
        allowlist("EDG", "LA")

        session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        projectId = createProject("Edge project", """["EDG","LA"]""", jql = null)

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @AfterEach
    fun resetFake() {

        fakeJira.clearScripts()
        fakeJira.responseDelayMillis = 0
        allowlist("EDG", "LA")

    }


    @Test
    fun `each issue's column and first-entry times are derived from the board`() {

        val data = chartData(projectId)

        assertThat(data.path("version").asInt()).isEqualTo(2)
        assertThat(data.path("startColumn").asString()).isEqualTo("Doing")
        assertThat(data.path("doneColumn").asString()).isEqualTo("Done")
        assertThat(names(data.path("columns"))).containsExactly("To Do", "Doing", "Review", "Done")

        // Reopened: back in Doing after Done; the age counts from the first-ever entry into Doing
        issue(data, "EDG-1").apply {
            assertThat(path("column").asString()).isEqualTo("Doing")
            assertThat(path("enteredCurrentColumnAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredDoneOrLaterAt").isNull).isTrue()
        }

        // Skipped in progress: straight to Done, so Start-or-later and Done-or-later are the same moment
        issue(data, "EDG-2").apply {
            assertThat(path("column").asString()).isEqualTo("Done")
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
            assertThat(path("enteredDoneOrLaterAt").asString()).isEqualTo("2026-06-04T09:00:00Z")
        }

        // A column holding several statuses: In Review then QA. Moving between them does not change the entry time
        issue(data, "EDG-3").apply {
            assertThat(path("column").asString()).isEqualTo("Review")
            assertThat(path("enteredCurrentColumnAt").asString()).isEqualTo("2026-06-05T09:00:00Z")
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-03T09:00:00Z")
        }

        // Its early transitions are beyond the capped changelog, but the bulk history still has them
        issue(data, "EDG-5").apply {
            assertThat(path("column").asString()).isEqualTo("Review")
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
        }

        issue(data, "EDG-7").apply {
            assertThat(path("enteredDoneOrLaterAt").asString()).isEqualTo("2026-06-07T09:00:00Z")
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
        }

    }


    @Test
    fun `a finished issue is flagged by whether it ever spent time in progress, and the never-in-progress ones are counted`() {

        val data = chartData(projectId)

        // Straight from To Do to Done
        assertThat(issue(data, "EDG-2").path("everInProgress").asBoolean()).isFalse()

        // Plain finished work, and one finished, reopened and finished again, both went through Doing
        assertThat(issue(data, "EDG-7").path("everInProgress").asBoolean()).isTrue()
        issue(data, "EDG-8").apply {
            assertThat(path("everInProgress").asBoolean()).isTrue()
            // Cycle time runs from the first entry into Doing to the latest finish
            assertThat(path("enteredStartOrLaterAt").asString()).isEqualTo("2026-06-02T09:00:00Z")
            assertThat(path("enteredDoneOrLaterAt").asString()).isEqualTo("2026-06-12T09:00:00Z")
        }

        // Straight to Done, sent back to To Do, straight to Done again: never in progress, whatever the number of finishes
        issue(data, "EDG-9").apply {
            assertThat(path("everInProgress").asBoolean()).isFalse()
            assertThat(path("enteredDoneOrLaterAt").asString()).isEqualTo("2026-06-09T09:00:00Z")
        }

        // Finished, but the board filter hides it: still in progress at some point, so it counts for cycle time
        issue(data, "EDG-10").apply {
            assertThat(path("onBoard").asBoolean()).isFalse()
            assertThat(path("everInProgress").asBoolean()).isTrue()
            assertThat(path("enteredDoneOrLaterAt").asString()).isEqualTo("2026-06-11T09:00:00Z")
        }

        // Reopened and open again: not done now, so it is not a "never in progress" issue whatever its history
        assertThat(issue(data, "EDG-1").path("enteredDoneOrLaterAt").isNull).isTrue()

        // Only done-now issues are counted: EDG-2 and EDG-9
        assertThat(data.path("neverInProgressCount").asInt()).isEqualTo(2)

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
    fun `issues outside the project's JQL scope are never returned`() {

        val tasks = fakeJira.site.issues.filter { it.issueType == "Task" }.map { it.key }
        val narrow = createProject("Tasks only", """["EDG"]""", jql = "issuetype = Task")

        val keys = mutableListOf<String>()
        chartData(narrow).path("issues").forEach { keys.add(it.path("key").asString()) }

        assertThat(keys).containsExactlyInAnyOrderElementsOf(tasks)
        assertThat(keys.size).isLessThan(fakeJira.site.issues.size)

    }


    @Test
    fun `removing a Jira project from the allowlist takes its issues out and re-adding restores them`() {

        assertThat(chartData(projectId).path("issues").size()).isGreaterThan(0)

        allowlist("LA")
        val without = chartData(projectId)
        assertThat(without.path("issues").size()).isZero()
        assertThat(without.path("disallowedJiraProjectKeys").toString()).contains("EDG")

        allowlist("EDG", "LA")
        val restored = chartData(projectId)
        assertThat(restored.path("issues").size()).isGreaterThan(0)
        assertThat(restored.path("disallowedJiraProjectKeys").size()).isZero()

    }


    @Test
    fun `a project whose keys are all disallowed gets a clear message`() {

        val only = createProject("Only EDG", """["EDG"]""", jql = null)

        allowlist("LA")
        val result = send("GET", "/api/amy/projects/$only/chart-data", session)

        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("no accessible Jira projects")

    }


    @Test
    fun `a Start or Done column that is gone from the board says the board changed`() {

        val changed = createProject("Will change", """["EDG"]""", jql = null)
        jdbcTemplate.update("update amy.amy_project set done_column = 'Renamed in Jira' where id = ?::uuid", changed)

        val result = send("GET", "/api/amy/projects/$changed/chart-data", session)

        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("board's columns have changed").contains("re-pick")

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
            inviteExpiresTimestamp = null,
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


    private fun allowlist(vararg keys: String) {

        this.jdbcTemplate.update("delete from amy.jira_project_allowlist_entry")
        keys.forEach { this.allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = it)) }

    }


    private fun createProject(name: String, keys: String, jql: String?): String {

        val jqlJson = jql?.let { "\"$it\"" } ?: "null"
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraProjectKeys":$keys,"jql":$jqlJson,"boardId":2,"startColumn":"Doing","doneColumn":"Done"}"""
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


    private fun names(columns: JsonNode): List<String> {

        val out = mutableListOf<String>()
        columns.forEach { out.add(it.path("name").asString()) }

        return out

    }


}

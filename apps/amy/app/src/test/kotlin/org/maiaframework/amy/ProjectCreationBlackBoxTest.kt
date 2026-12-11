package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeFilter
import org.maiaframework.amy.jira.fake.FakeJiraSite
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper


/** Creating an Amy project through the HTTP API, with Jira played by the fake. */
class ProjectCreationBlackBoxTest : AbstractBlackBoxTest() {



    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    private lateinit var originalSite: FakeJiraSite


    @BeforeEach
    fun scriptFilters() {

        originalSite = fakeJira.site
        fakeJira.site = originalSite.copy(
            filters = listOf(
                FakeFilter(BUGS_FILTER, "Team bugs", "Ada Lovelace", "project = LA AND issuetype = Bug ORDER BY created"),
                FakeFilter(MINE_FILTER, "My issues", "Grace Hopper", "project = LA AND assignee = currentUser()")
            )
        )

    }


    @AfterEach
    fun resetFakeJira() {

        fakeJira.site = originalSite
        fakeJira.clearScripts()

    }


    @Test
    fun `the form is built from Jira`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val boards = send("GET", "/api/amy/boards", session)
        assertThat(boards).hasStatusOk()
        assertThat(boards.response.contentAsString).contains("LA board")

        val columns = mapper.readTree(send("GET", "/api/amy/boards/1/columns", session).response.contentAsString)
        val names = mutableListOf<String>().also { list -> columns.path("columns").forEach { list.add(it.asString()) } }
        // The Backlog column has no statuses, so it is left out; no column is suggested for any role
        assertThat(names).containsExactly("Triage", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup", "Done")
        assertThat(columns.has("defaultStartColumn")).isFalse()

    }


    @Test
    fun `the summary counts the issues in scope and how many of them the board returns`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val all = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"boardId":1}""").response.contentAsString
        )
        // With no filter the scope is the board itself; its filter drops the 13 epics
        assertThat(all.path("issuesOnBoard").asInt()).isBetween(1, 64)
        assertThat(all.path("issuesInScope").asInt()).isEqualTo(all.path("issuesOnBoard").asInt())
        assertThat(all.path("usesCurrentUser").asBoolean()).isFalse()

        val bugs = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$BUGS_FILTER"}""").response.contentAsString
        )
        assertThat(bugs.path("issuesInScope").asInt()).isEqualTo(19)
        assertThat(bugs.has("issuesOnBoard") && !bugs.path("issuesOnBoard").isNull).isFalse()

        val bugsOnBoard = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$BUGS_FILTER","boardId":1}""").response.contentAsString
        )
        assertThat(bugsOnBoard.path("issuesInScope").asInt()).isEqualTo(19)
        assertThat(bugsOnBoard.path("issuesOnBoard").asInt()).isBetween(1, 19)

    }


    @Test
    fun `the summary warns when the filter uses currentUser`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val summary = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$MINE_FILTER"}""").response.contentAsString
        )

        assertThat(summary.path("usesCurrentUser").asBoolean()).isTrue()

    }


    @Test
    fun `the summary refuses a filter Jira does not have, or cannot run`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"99999"}""")).hasStatus(400)

        fakeJira.script(
            "/rest/api/3/search/jql",
            ScriptedResponse(400, body = """{"errorMessages":["Field 'nonsense' does not exist or you do not have permission to view it."]}""")
        )
        val failed = send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$BUGS_FILTER"}""")
        assertThat(failed).hasStatus(400)
        assertThat(failed.response.contentAsString).contains("Field 'nonsense' does not exist")

    }


    @Test
    fun `saving creates the project, its admin group, the creator's membership and the link`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val created = send("POST", "/api/amy/projects", session, projectJson("Saved project"))
        assertThat(created).hasStatus(201)
        val createdTree = mapper.readTree(created.response.contentAsString)
        val projectId = createdTree.path("id").asString()
        assertThat(createdTree.path("jiraFilterId").asString()).isEqualTo(BUGS_FILTER)

        // The roles come back from the API by column name; there is no Start column
        val details = mapper.readTree(send("GET", "/api/amy/projects/$projectId", session).response.contentAsString)
        assertThat(details.path("triageColumn").asString()).isEqualTo("Triage")
        assertThat(details.path("backlogColumns").toList().map { it.asString() }).containsExactly("Feature Backlog", "Tech Backlog")
        assertThat(details.path("doneColumn").asString()).isEqualTo("Done")
        assertThat(details.has("startColumn")).isFalse()
        assertThat(createdTree.has("jiraFilterName")).isFalse()

        val row = jdbcTemplate.queryForMap(
            "select name, jira_filter_id, board_id, triage_column, backlog_columns, done_column from amy.amy_project where id = ?::uuid", projectId
        )
        assertThat(row["name"]).isEqualTo("Saved project")
        assertThat(row["board_id"]).isEqualTo(1L)
        assertThat(row["triage_column"]).isEqualTo("Triage")
        assertThat((row["backlog_columns"] as java.sql.Array).array as Array<*>).containsExactly("Feature Backlog", "Tech Backlog")
        assertThat(row["done_column"]).isEqualTo("Done")
        // The project remembers the filter, not a copy of its JQL
        assertThat(row["jira_filter_id"]).isEqualTo(BUGS_FILTER)

        val adminGroups = jdbcTemplate.queryForList(
            """select g.name, g.authorities from amy.user_group g
               join amy.group_project_link l on l.user_group_id = g.id
               join amy.user_group_membership m on m.user_group_id = g.id
               join amy.user u on u.id = m.user_id
               where l.amy_project_id = ?::uuid and u.email_address = ?""", projectId, ADMIN_EMAIL
        )
        assertThat(adminGroups).hasSize(1)
        assertThat(adminGroups[0]["name"]).isEqualTo("Saved project admins")
        assertThat(adminGroups[0]["authorities"].toString()).contains("AMY_PROJECT_ADMIN")

        assertThat(send("GET", "/api/amy/projects", session).response.contentAsString).contains("Saved project")

    }


    @Test
    fun `creating with no filter scopes the project by its board alone`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val created = send("POST", "/api/amy/projects", session, projectJson("No filter", filterId = null))
        assertThat(created).hasStatus(201)
        val projectId = mapper.readTree(created.response.contentAsString).path("id").asString()

        val row = jdbcTemplate.queryForMap("select jira_filter_id from amy.amy_project where id = ?::uuid", projectId)
        assertThat(row["jira_filter_id"]).isNull()

        val details = send("GET", "/api/amy/projects/$projectId", session)
        assertThat(mapper.readTree(details.response.contentAsString).path("jiraFilterId").isNull).isTrue()

    }


    @Test
    fun `project details return the filter's current name, owner and JQL`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val projectId = mapper.readTree(
            send("POST", "/api/amy/projects", session, projectJson("Detailed")).response.contentAsString
        ).path("id").asString()

        fakeJira.site = fakeJira.site.copy(filters = fakeJira.site.filters.map {
            if (it.id == BUGS_FILTER) it.copy(name = "Team bugs, renamed", jql = "project = LA AND issuetype = Bug ORDER BY key") else it
        })

        val details = mapper.readTree(send("GET", "/api/amy/projects/$projectId", session).response.contentAsString)
        assertThat(details.path("jiraFilterId").asString()).isEqualTo(BUGS_FILTER)
        assertThat(details.path("jiraFilterName").asString()).isEqualTo("Team bugs, renamed")
        assertThat(details.path("jiraFilterOwner").asString()).isEqualTo("Ada Lovelace")
        assertThat(details.path("jiraFilterJql").asString()).isEqualTo("project = LA AND issuetype = Bug ORDER BY key")

    }


    @Test
    fun `project details leave the filter's name, owner and JQL null when Jira cannot show it`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val projectId = mapper.readTree(
            send("POST", "/api/amy/projects", session, projectJson("Orphaned")).response.contentAsString
        ).path("id").asString()

        fakeJira.site = fakeJira.site.copy(filters = fakeJira.site.filters.filter { it.id != BUGS_FILTER })

        val details = send("GET", "/api/amy/projects/$projectId", session)
        assertThat(details).hasStatusOk()
        val tree = mapper.readTree(details.response.contentAsString)
        assertThat(tree.path("jiraFilterId").asString()).isEqualTo(BUGS_FILTER)
        assertThat(tree.path("jiraFilterName").isNull).isTrue()
        assertThat(tree.path("jiraFilterOwner").isNull).isTrue()
        assertThat(tree.path("jiraFilterJql").isNull).isTrue()

    }


    @Test
    fun `the project list names each project's filter by id and asks Jira nothing about filters`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val projectId = mapper.readTree(
            send("POST", "/api/amy/projects", session, projectJson("Listed")).response.contentAsString
        ).path("id").asString()
        send("POST", "/api/amy/projects", session, projectJson("Listed too", filterId = MINE_FILTER))
        val before = fakeJira.requestsTo("/rest/api/3/filter").size

        val listed = mapper.readTree(send("GET", "/api/amy/projects", session).response.contentAsString)

        var listedFilter: String? = null
        listed.forEach { if (it.path("id").asString() == projectId) listedFilter = it.path("jiraFilterId").asString() }
        assertThat(listedFilter).isEqualTo(BUGS_FILTER)
        assertThat(fakeJira.requestsTo("/rest/api/3/filter").size).isEqualTo(before)

    }


    @Test
    fun `a filter id Jira does not accept is refused, saying so rather than that the filter is missing`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        fakeJira.script("/rest/api/3/filter/", ScriptedResponse(400, body = """{"errorMessages":["The filter id is not valid."]}"""))
        val refused = send("POST", "/api/amy/projects", session, projectJson("Bad id"))
        assertThat(refused).hasStatus(400)
        assertThat(refused.response.contentAsString).contains("did not accept the filter id").contains("The filter id is not valid.")
        assertThat(refused.response.contentAsString).doesNotContain("not shared")

        val missing = send("POST", "/api/amy/projects", session, projectJson("Missing", filterId = "99999"))
        assertThat(missing).hasStatus(400)
        assertThat(missing.response.contentAsString).contains("no filter with id '99999'").contains("not shared with amy")

    }


    @Test
    fun `an ORDER BY on a new line is stripped from the filter's scope`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        fakeJira.site = fakeJira.site.copy(
            filters = fakeJira.site.filters + FakeFilter("10020", "Multiline", "Ada Lovelace", "project = LA AND issuetype = Bug\nORDER BY created\nDESC")
        )

        val preview = send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"10020"}""")

        assertThat(preview).hasStatusOk()
        val jqls = fakeJira.requestsTo("/rest/api/3/search/jql").map { it.query.orEmpty() }
        assertThat(jqls.last()).contains("jql=project").doesNotContain("ORDER").doesNotContain("DESC")

    }


    @Test
    fun `a filter Jira does not have, or cannot run, is refused and saves nothing`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("POST", "/api/amy/projects", session, projectJson("Gone filter", filterId = "99999"))).hasStatus(400)

        fakeJira.script(
            "/rest/api/3/search/jql",
            ScriptedResponse(400, body = """{"errorMessages":["Unbounded JQL queries are not allowed here."]}""")
        )
        val unbounded = send("POST", "/api/amy/projects", session, projectJson("Unbounded filter"))
        assertThat(unbounded).hasStatus(400)
        assertThat(unbounded.response.contentAsString).contains("Unbounded JQL queries are not allowed here.")

        assertThat(projectCount("Gone filter") + projectCount("Unbounded filter")).isZero()

    }


    @Test
    fun `a filter that uses currentUser is flagged but still saves`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val flagged = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$MINE_FILTER","boardId":1}""").response.contentAsString
        )
        assertThat(flagged.path("usesCurrentUser").asBoolean()).isTrue()

        val saved = send("POST", "/api/amy/projects", session, projectJson("Mine", filterId = MINE_FILTER))
        assertThat(saved).hasStatus(201)
        assertThat(projectCount("Mine")).isEqualTo(1)

        val plain = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"$BUGS_FILTER"}""").response.contentAsString
        )
        assertThat(plain.path("usesCurrentUser").asBoolean()).isFalse()

    }


    @Test
    fun `a filter with no query is refused on preview and on save`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        fakeJira.site = fakeJira.site.copy(filters = fakeJira.site.filters + FakeFilter("10009", "Empty", "Ada Lovelace", "ORDER BY created"))

        val preview = send("POST", "/api/amy/projects/scope-summary", session, """{"jiraFilterId":"10009"}""")
        assertThat(preview).hasStatus(400)
        assertThat(preview.response.contentAsString).contains("no query")

        assertThat(send("POST", "/api/amy/projects", session, projectJson("Empty filter", filterId = "10009"))).hasStatus(400)
        assertThat(projectCount("Empty filter")).isZero()

    }


    @Test
    fun `no project table keeps a typed JQL column`() {

        // This shows the schema after every migration has run on a fresh database. It cannot show that a row which held JQL
        // before the migration loses it (Flyway has already run by the time a test can seed a row); dropping the column is what
        // guarantees that, because nothing is left for the application to read.
        val columns = jdbcTemplate.queryForList(
            "select table_name from information_schema.columns where table_schema = 'amy' and column_name = 'jql'", String::class.java
        )

        assertThat(columns).isEmpty()

    }


    @Test
    fun `a project is scoped by its board alone and no response carries a jql field`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        // A client that still sends the old typed JQL is not scoped by it: the board is the scope
        val summary = send("POST", "/api/amy/projects/scope-summary", session, """{"boardId":1,"jql":"issuetype = Bug"}""")
        assertThat(summary).hasStatusOk()
        val summaryTree = mapper.readTree(summary.response.contentAsString)
        assertThat(summaryTree.path("issuesInScope").asInt()).isEqualTo(summaryTree.path("issuesOnBoard").asInt())
        assertThat(summaryTree.has("jql")).isFalse()

        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Board only ${java.util.UUID.randomUUID()}","jql":"issuetype = Bug","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        assertThat(created).hasStatus(201)
        val createdTree = mapper.readTree(created.response.contentAsString)
        assertThat(createdTree.has("jql")).isFalse()

        val details = mapper.readTree(send("GET", "/api/amy/projects/${createdTree.path("id").asString()}", session).response.contentAsString)
        assertThat(details.has("jql")).isFalse()
        assertThat(details.path("jiraFilterId").isNull).isTrue()

        val listed = mapper.readTree(send("GET", "/api/amy/projects", session).response.contentAsString)
        assertThat(listed.toString()).doesNotContain("\"jql\"")

    }


    @Test
    fun `roles that break the rule are refused with the rule's message and nothing is stored`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val doneMeansDone = "Done means Done: work needed after it should be raised as a new work item"
        val feature = "Feature Backlog"
        val tech = "Tech Backlog"

        // The LA board reads Triage, Feature Backlog, Tech Backlog, In Progress, Ready for Release, Cleanup, Done
        val refusals = listOf(
            Refusal("No Triage", "", listOf(feature, tech), "Done", "Choose the Triage column."),
            Refusal("No Backlog", "Triage", emptyList(), "Done", "Choose at least one Backlog column."),
            Refusal("No Done", "Triage", listOf(feature, tech), "", "Choose the Done column."),
            Refusal("Not a column", "Nowhere", listOf(feature), "Done", "The Triage column 'Nowhere' is not a column of the board."),
            Refusal("Triage and Backlog", "Triage", listOf("Triage", tech), "Done", "The column 'Triage' cannot be both the Triage column and the Backlog column."),
            Refusal("Backlog and Done", "Triage", listOf(feature, "Done"), "Done", "The column 'Done' cannot be both the Backlog column and the Done column."),
            Refusal("Backlog twice", "Triage", listOf(feature, feature), "Done", "The Backlog column 'Feature Backlog' is chosen twice."),
            Refusal("Triage not first", feature, listOf(tech), "Done", "The Triage column must be the first column of the board that has statuses."),
            Refusal("Backlog before Triage", feature, listOf("Triage"), "Done", "The Backlog columns must come after the Triage column."),
            Refusal("Backlog after Started", "Triage", listOf(feature, "In Progress"), "Done", "The Backlog columns must follow the Triage column with no Started column between them."),
            Refusal("Columns after Done", "Triage", listOf(feature, tech), "Cleanup", doneMeansDone),
            Refusal("No Started", "Triage", listOf(feature, tech, "In Progress", "Ready for Release", "Cleanup"), "Done", "The board needs at least one Started column between the Backlog columns and the Done column.")
        )

        refusals.forEach { refusal ->
            val result = send("POST", "/api/amy/projects", session, projectJson(refusal.name, triage = refusal.triage, backlog = refusal.backlog, done = refusal.done))

            assertThat(result).hasStatus(400)
            assertThat(result.response.contentAsString).describedAs(refusal.name).contains(refusal.message)
            assertThat(projectCount(refusal.name)).describedAs(refusal.name).isZero()
        }

        assertThat(send("POST", "/api/amy/projects", session, projectJson("Wrong board", boardId = 999))).hasStatus(400)
        assertThat(projectCount("Wrong board")).isZero()

    }


    @Test
    fun `a board with a column with statuses after Done cannot get valid roles`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val site = fakeJira.site
        fakeJira.site = site.copy(boards = site.boards.map { board ->
            if (board.id == 1L) board.copy(columns = board.columns + org.maiaframework.amy.jira.fake.FakeColumn("Shipped", listOf("10000"))) else board
        })

        val result = send("POST", "/api/amy/projects", session, projectJson("After Done"))

        assertThat(result).hasStatus(400)
        assertThat(result.response.contentAsString).contains("Done means Done: work needed after it should be raised as a new work item")
        assertThat(projectCount("After Done")).isZero()

    }


    @Test
    fun `a bypassed form is refused when the request carries no roles at all`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val result = send("POST", "/api/amy/projects", session, """{"name":"No roles","boardId":1}""")

        assertThat(result).hasStatus(400)
        assertThat(projectCount("No roles")).isZero()

    }


    @Test
    fun `a project name that is already taken is refused`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("POST", "/api/amy/projects", session, projectJson("Twice"))).hasStatus(201)
        val again = send("POST", "/api/amy/projects", session, projectJson("Twice"))

        assertThat(again).hasStatus(409)
        assertThat(again.response.contentAsString).contains("already exists")

    }


    @Test
    fun `a failure from Jira is reported clearly and saves nothing`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        fakeJira.script("/rest/agile/1.0/board", ScriptedResponse(401, body = "{}"))
        val failed = send("POST", "/api/amy/projects", session, projectJson("Jira down"))

        assertThat(failed).hasStatus(502)
        assertThat(failed.response.contentAsString).contains("can't sign in to Jira").doesNotContain(org.maiaframework.amy.jira.fake.FakeJiraServer.DEFAULT_TOKEN)
        assertThat(projectCount("Jira down")).isZero()

    }


    @Test
    fun `a user who is not a system admin can use the form and create a project`() {

        if (this.userRepo.findOneOrNullByEmailAddress(EmailAddress("viewer@amy.test")) == null) {
            this.userRepo.insert(
                UserEntity.newInstance(
                    authorities = listOf(Authority("AMY_PROJECT_VIEW")),
                    emailAddress = EmailAddress("viewer@amy.test"),
                    encryptedPassword = this.passwordEncoder.encode("a-viewer-password-123"),
                    name = "Viewer",
                    state = UserState.ACTIVE
                )
            )
        }
        val session = signedIn("viewer@amy.test", "a-viewer-password-123")

        assertThat(send("GET", "/api/amy/boards", session)).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects", session)).hasStatusOk()
        assertThat(send("POST", "/api/amy/projects", session, projectJson("By an ordinary user"))).hasStatus(201)

    }


    private fun projectCount(name: String): Int {

        return jdbcTemplate.queryForObject("select count(*) from amy.amy_project where name = ?", Int::class.java, name)!!

    }


    private fun projectJson(
        name: String,
        boardId: Long = 1,
        triage: String = "Triage",
        backlog: List<String> = listOf("Feature Backlog", "Tech Backlog"),
        done: String = "Done",
        filterId: String? = BUGS_FILTER
    ): String {

        val filterJson = filterId?.let { "\"$it\"" } ?: "null"
        return """{"name":"$name","jiraFilterId":$filterJson,"boardId":$boardId,"triageColumn":"$triage","backlogColumns":${backlog.joinToString(",", "[", "]") { "\"$it\"" }},"doneColumn":"$done"}"""

    }


    private data class Refusal(val name: String, val triage: String, val backlog: List<String>, val done: String, val message: String)


    private companion object {

        const val BUGS_FILTER = "10001"

        const val MINE_FILTER = "10002"

    }


}

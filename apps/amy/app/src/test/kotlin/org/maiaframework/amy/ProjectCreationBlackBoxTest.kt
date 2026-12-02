package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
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
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo


    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    @BeforeAll
    fun allowlistLa() {

        if (this.allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            this.allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }

    }


    @AfterEach
    fun resetFakeJira() {

        fakeJira.clearScripts()

    }


    @Test
    fun `the form is built from the allowlist and from Jira`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("GET", "/api/amy/jira-projects", session).response.contentAsString).contains("\"LA\"")

        val boards = send("GET", "/api/amy/boards?projectKeys=LA", session)
        assertThat(boards).hasStatusOk()
        assertThat(boards.response.contentAsString).contains("LA board")

        val columns = mapper.readTree(send("GET", "/api/amy/boards/1/columns", session).response.contentAsString)
        val names = mutableListOf<String>().also { list -> columns.path("columns").forEach { list.add(it.asString()) } }
        // The Backlog column has no statuses, so it is left out; Start defaults to In Progress
        assertThat(names).containsExactly("Triage", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup", "Done")
        assertThat(columns.path("defaultStartColumn").asString()).isEqualTo("In Progress")

    }


    @Test
    fun `the summary counts the issues in scope and how many of them the board returns`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val all = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraProjectKeys":["LA"],"boardId":1}""").response.contentAsString
        )
        assertThat(all.path("issuesInScope").asInt()).isEqualTo(77)
        // The board's filter drops the 13 epics
        assertThat(all.path("issuesOnBoard").asInt()).isBetween(1, 64)

        val bugs = mapper.readTree(
            send("POST", "/api/amy/projects/scope-summary", session, """{"jiraProjectKeys":["LA"],"jql":"issuetype = Bug ORDER BY created"}""").response.contentAsString
        )
        assertThat(bugs.path("issuesInScope").asInt()).isEqualTo(19)
        assertThat(bugs.has("issuesOnBoard") && !bugs.path("issuesOnBoard").isNull).isFalse()

    }


    @Test
    fun `saving creates the project, its admin group, the creator's membership and the link`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val created = send("POST", "/api/amy/projects", session, projectJson("Saved project"))
        assertThat(created).hasStatus(201)
        val projectId = mapper.readTree(created.response.contentAsString).path("id").asString()

        val row = jdbcTemplate.queryForMap(
            "select name, jira_project_keys, jql, board_id, start_column, done_column from amy.amy_project where id = ?::uuid", projectId
        )
        assertThat(row["name"]).isEqualTo("Saved project")
        assertThat(row["board_id"]).isEqualTo(1L)
        assertThat(row["start_column"]).isEqualTo("In Progress")
        assertThat(row["done_column"]).isEqualTo("Done")
        assertThat(row["jql"]).isEqualTo("issuetype = Bug")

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
    fun `a Jira project that is not on the allowlist is refused`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val refused = send("POST", "/api/amy/projects", session, projectJson("Sneaky", keys = """["LA","SECRET"]"""))
        assertThat(refused).hasStatus(400)
        assertThat(refused.response.contentAsString).contains("SECRET").contains("not on the allowlist")
        assertThat(projectCount("Sneaky")).isZero()

        assertThat(send("GET", "/api/amy/boards?projectKeys=SECRET", session)).hasStatus(400)
        assertThat(send("POST", "/api/amy/projects/scope-summary", session, """{"jiraProjectKeys":["SECRET"]}""")).hasStatus(400)

    }


    @Test
    fun `columns that are not on the board, or are the wrong way round, are refused`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("POST", "/api/amy/projects", session, projectJson("Bad start", start = "Nowhere"))).hasStatus(400)
        assertThat(send("POST", "/api/amy/projects", session, projectJson("Backwards", start = "Done", done = "Triage"))).hasStatus(400)
        assertThat(send("POST", "/api/amy/projects", session, projectJson("Wrong board", boardId = 999))).hasStatus(400)

        assertThat(projectCount("Bad start") + projectCount("Backwards") + projectCount("Wrong board")).isZero()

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
                    inviteExpiresTimestamp = null,
                    encryptedPassword = this.passwordEncoder.encode("a-viewer-password-123"),
                    name = "Viewer",
                    state = UserState.ACTIVE
                )
            )
        }
        val session = signedIn("viewer@amy.test", "a-viewer-password-123")

        assertThat(send("GET", "/api/amy/jira-projects", session)).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects", session)).hasStatusOk()
        assertThat(send("POST", "/api/amy/projects", session, projectJson("By an ordinary user"))).hasStatus(201)

    }


    private fun projectCount(name: String): Int {

        return jdbcTemplate.queryForObject("select count(*) from amy.amy_project where name = ?", Int::class.java, name)!!

    }


    private fun projectJson(
        name: String,
        keys: String = """["LA"]""",
        boardId: Long = 1,
        start: String = "In Progress",
        done: String = "Done"
    ): String {

        return """{"name":"$name","jiraProjectKeys":$keys,"jql":"issuetype = Bug","boardId":$boardId,"startColumn":"$start","doneColumn":"$done"}"""

    }


}

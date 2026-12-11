package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeFilter
import org.maiaframework.amy.jira.fake.FakeJiraSite
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.maiaframework.amy.project.GroupProjectLinkEntity
import org.maiaframework.amy.project.GroupProjectLinkRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** Reading, changing and deleting a project's details through the HTTP API, as different kinds of user. */
class ProjectSettingsBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var linkRepo: GroupProjectLinkRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private val mapper = JsonMapper.builder().build()

    private val suffix = UUID.randomUUID().toString().take(8)

    private lateinit var originalSite: FakeJiraSite


    @BeforeEach
    fun scriptFilters() {

        originalSite = fakeJira.site
        fakeJira.site = originalSite.copy(
            filters = listOf(
                FakeFilter(BUGS_FILTER, "Team bugs", "Ada Lovelace", "project = LA AND issuetype = Bug ORDER BY created"),
                FakeFilter(STORIES_FILTER, "Team stories", "Grace Hopper", "project = LA AND issuetype = Story")
            )
        )

    }


    @AfterEach
    fun resetFakeJira() {

        fakeJira.site = originalSite
        fakeJira.clearScripts()

    }


    @Test
    fun `a project admin reads the stored details`() {

        val (admin, project) = newProjectWithAdmin("read")

        val details = send("GET", "/api/amy/projects/$project", admin)

        assertThat(details).hasStatusOk()
        val tree = mapper.readTree(details.response.contentAsString)
        assertThat(tree.path("name").asString()).isEqualTo("Settings read $suffix")
        assertThat(tree.has("jql")).isFalse()
        assertThat(tree.path("boardId").asLong()).isEqualTo(1L)
        assertThat(tree.path("triageColumn").asString()).isEqualTo("Triage")
        assertThat(tree.path("backlogColumns").toList().map { it.asString() }).containsExactly("Feature Backlog", "Tech Backlog")
        assertThat(tree.has("startColumn")).isFalse()
        assertThat(tree.path("doneColumn").asString()).isEqualTo("Done")

    }


    @Test
    fun `saving changes the project and the dashboard reflects it`() {

        val (admin, project) = newProjectWithAdmin("edit")

        val saved = send("PUT", "/api/amy/projects/$project", admin, projectJson("Renamed $suffix", backlog = listOf("Feature Backlog")))
        assertThat(saved).hasStatusOk()

        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project/chart-data", admin).response.contentAsString)
        assertThat(tree.path("projectName").asString()).isEqualTo("Renamed $suffix")
        assertThat(tree.path("backlogColumns").toList().map { it.asString() }).containsExactly("Feature Backlog")

    }


    @Test
    fun `the filter can be set, changed and cleared, and the summary names it`() {

        val (admin, project) = newProjectWithAdmin("filter")

        val set = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings filter $suffix", filterId = BUGS_FILTER))
        assertThat(set).hasStatusOk()
        val setTree = mapper.readTree(set.response.contentAsString)
        assertThat(setTree.path("jiraFilterId").asString()).isEqualTo(BUGS_FILTER)
        assertThat(setTree.has("jiraFilterName")).isFalse()
        assertThat(storedFilter(project)).isEqualTo(BUGS_FILTER)

        val changed = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings filter $suffix", filterId = STORIES_FILTER))
        assertThat(changed).hasStatusOk()
        val details = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(details.path("jiraFilterId").asString()).isEqualTo(STORIES_FILTER)
        assertThat(details.path("jiraFilterName").asString()).isEqualTo("Team stories")

        val cleared = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings filter $suffix", filterId = null))
        assertThat(cleared).hasStatusOk()
        assertThat(mapper.readTree(cleared.response.contentAsString).path("jiraFilterId").isNull).isTrue()
        assertThat(storedFilter(project)).isNull()
        val after = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(after.path("jiraFilterId").isNull).isTrue()
        assertThat(after.path("jiraFilterName").isNull).isTrue()

    }


    @Test
    fun `a filter Jira does not have, or cannot run, is refused on save and changes nothing`() {

        val (admin, project) = newProjectWithAdmin("badfilter")
        assertThat(send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings badfilter $suffix", filterId = BUGS_FILTER))).hasStatusOk()

        assertThat(send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings badfilter $suffix", filterId = "99999"))).hasStatus(400)

        fakeJira.script(
            "/rest/api/3/search/jql",
            ScriptedResponse(400, body = """{"errorMessages":["Unbounded JQL queries are not allowed here."]}""")
        )
        val unbounded = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings badfilter $suffix", filterId = STORIES_FILTER))
        assertThat(unbounded).hasStatus(400)
        assertThat(unbounded.response.contentAsString).contains("Unbounded JQL queries are not allowed here.")

        assertThat(storedFilter(project)).isEqualTo(BUGS_FILTER)

    }


    @Test
    fun `invalid changes are refused with a message and change nothing`() {

        val (admin, project) = newProjectWithAdmin("invalid")

        val refusals = mapOf(
            projectJson("Settings invalid $suffix", board = 999) to "board",
            projectJson("Settings invalid $suffix", triage = "Nowhere") to "The Triage column 'Nowhere' is not a column of the board.",
            projectJson("Settings invalid $suffix", done = "Nowhere") to "The Done column 'Nowhere' is not a column of the board.",
            projectJson("Settings invalid $suffix", backlog = emptyList()) to "Choose at least one Backlog column.",
            projectJson("Settings invalid $suffix", triage = "Feature Backlog", backlog = listOf("Tech Backlog")) to "The Triage column must be the first column",
            projectJson("Settings invalid $suffix", done = "Cleanup") to "Done means Done: work needed after it should be raised as a new work item",
        )

        refusals.forEach { (body, message) ->
            val result = send("PUT", "/api/amy/projects/$project", admin, body)
            assertThat(result.response.status).describedAs(body).isEqualTo(400)
            assertThat(result.response.contentAsString).describedAs(body).contains(message)
        }

        val details = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(details.path("name").asString()).isEqualTo("Settings invalid $suffix")

    }


    @Test
    fun `a duplicate project name is refused as it is on creation`() {

        val (admin, project) = newProjectWithAdmin("dupe")
        newProjectWithAdmin("dupe-other")

        val result = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings dupe-other $suffix"))

        assertThat(result.response.status).isEqualTo(409)
        // Saving under its own name is not a duplicate
        assertThat(send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings dupe $suffix"))).hasStatusOk()

    }


    @Test
    fun `a viewer, a user with no group and an unknown id are refused`() {

        val (_, project) = newProjectWithAdmin("refuse")
        val viewer = signedIn(user("viewer-refuse", "AMY_PROJECT_VIEW", project))
        val outsider = signedIn(user("outsider-refuse", null, null))

        for (verb in listOf("GET" to null, "PUT" to projectJson("Hijack $suffix"), "DELETE" to null)) {
            assertThat(send(verb.first, "/api/amy/projects/$project", viewer, verb.second).response.status).describedAs("viewer ${verb.first}").isEqualTo(403)
            assertThat(send(verb.first, "/api/amy/projects/$project", outsider, verb.second).response.status).describedAs("outsider ${verb.first}").isEqualTo(404)
            assertThat(send(verb.first, "/api/amy/projects/${UUID.randomUUID()}", outsider, verb.second).response.status).isEqualTo(404)
        }

        assertThat(count("select count(*) from amy.amy_project where id = ?::uuid", project)).isEqualTo(1)

    }


    @Test
    fun `deleting a project removes it, its links, and the groups linked only to it, but keeps shared groups`() {

        val (admin, project) = newProjectWithAdmin("delete")
        val other = createProject(signedIn(ADMIN_EMAIL, ADMIN_PASSWORD), "Settings delete-other $suffix")

        val exclusive = group("exclusive", "AMY_PROJECT_VIEW", project)
        val shared = group("shared", "AMY_PROJECT_VIEW", project)
        this.linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(other), userGroup = shared))
        val member = user("member-delete", null, null)
        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = member.id, userGroup = exclusive))
        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = member.id, userGroup = shared))

        val deleted = send("DELETE", "/api/amy/projects/$project", admin)

        assertThat(deleted.response.status).isEqualTo(204)
        assertThat(count("select count(*) from amy.amy_project where id = ?::uuid", project)).isZero()
        assertThat(count("select count(*) from amy.group_project_link where amy_project_id = ?::uuid", project)).isZero()
        assertThat(count("select count(*) from amy.user_group where id = ?", exclusive)).isZero()
        assertThat(count("select count(*) from amy.user_group_membership where user_group_id = ?", exclusive)).isZero()
        // The creator's own admin group was linked only to this project too
        assertThat(count("select count(*) from amy.user_group where name = ?", "Settings delete $suffix admins")).isZero()
        // The shared group stays, linked to the other project only, with its membership
        assertThat(count("select count(*) from amy.user_group where id = ?", shared)).isEqualTo(1)
        assertThat(count("select count(*) from amy.group_project_link where user_group_id = ?", shared)).isEqualTo(1)
        assertThat(count("select count(*) from amy.user_group_membership where user_group_id = ?", shared)).isEqualTo(1)
        assertThat(count("select count(*) from amy.amy_project where id = ?::uuid", other)).isEqualTo(1)

        // Other users' access is unaffected, and the project is gone for everyone
        assertThat(send("GET", "/api/amy/projects/$project/chart-data", admin).response.status).isEqualTo(404)

    }


    @Test
    fun `a project with no waiting columns reads back an empty list`() {

        val (admin, project) = newProjectWithAdmin("nowaiting")

        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)

        assertThat(tree.path("waitingColumns").isArray).isTrue()
        assertThat(strings(tree.path("waitingColumns"))).isEmpty()

    }


    @Test
    fun `waiting columns are stored on create and update and read back`() {

        val admin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val created = send("POST", "/api/amy/projects", admin, projectJson("Waiting create $suffix", waiting = listOf("In Progress")))
        assertThat(created).hasStatus(201)
        val project = mapper.readTree(created.response.contentAsString).path("id").asString()

        val first = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(first.path("waitingColumns"))).containsExactly("In Progress")

        val saved = send("PUT", "/api/amy/projects/$project", admin, projectJson("Waiting create $suffix", waiting = listOf("Ready for Release", "Cleanup")))
        assertThat(saved).hasStatusOk()
        val second = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(second.path("waitingColumns"))).containsExactly("Ready for Release", "Cleanup")

    }


    @Test
    fun `a column that is not a Started column cannot be marked waiting`() {

        val (admin, project) = newProjectWithAdmin("badwaiting")

        listOf("Triage", "Feature Backlog", "Done", "Nowhere").forEach { column ->
            val refused = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings badwaiting $suffix", waiting = listOf(column)))
            assertThat(refused).hasStatus(400)
        }
        val created = send("POST", "/api/amy/projects", admin, projectJson("Waiting refused $suffix", waiting = listOf("Done")))
        assertThat(created).hasStatus(400)

        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(tree.path("waitingColumns"))).isEmpty()

    }


    @Test
    fun `re-marking a waiting column as Triage, Backlog or Done clears its waiting mark without error`() {

        val (admin, project) = newProjectWithAdmin("remark")
        val name = "Settings remark $suffix"
        assertThat(send("PUT", "/api/amy/projects/$project", admin, projectJson(name, waiting = listOf("In Progress", "Ready for Release", "Cleanup")))).hasStatusOk()

        // In Progress becomes a third Backlog column; the UI still holds its old waiting mark
        val remarked = send(
            "PUT", "/api/amy/projects/$project", admin,
            projectJson(name, backlog = listOf("Feature Backlog", "Tech Backlog", "In Progress"), waiting = listOf("In Progress", "Ready for Release", "Cleanup"))
        )
        assertThat(remarked).hasStatusOk()

        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(tree.path("waitingColumns"))).containsExactly("Ready for Release", "Cleanup")

    }


    @Test
    fun `a waiting mark on a column that left the board stays stored and breaks nothing`() {

        val (admin, project) = newProjectWithAdmin("stale")
        this.jdbcTemplate.update("update amy.amy_project set waiting_columns = '{In Progress,Gone Column}' where id = ?::uuid", project)

        val details = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(details.path("waitingColumns"))).containsExactly("In Progress", "Gone Column")

        assertThat(send("GET", "/api/amy/projects/$project/chart-data", admin)).hasStatusOk()

        val saved = send("PUT", "/api/amy/projects/$project", admin, projectJson("Settings stale $suffix", waiting = listOf("In Progress", "Gone Column")))
        assertThat(saved).hasStatusOk()
        val after = mapper.readTree(send("GET", "/api/amy/projects/$project", admin).response.contentAsString)
        assertThat(strings(after.path("waitingColumns"))).containsExactly("In Progress", "Gone Column")

    }


    private fun strings(node: tools.jackson.databind.JsonNode): List<String> = mutableListOf<String>().also { list -> node.forEach { list.add(it.asString()) } }


    private fun storedFilter(project: String): String? =
        this.jdbcTemplate.queryForObject("select jira_filter_id from amy.amy_project where id = ?::uuid", String::class.java, project)


    private fun count(sql: String, arg: Any): Int = this.jdbcTemplate.queryForObject(sql, Int::class.java, arg)!!


    private fun newProjectWithAdmin(name: String): Pair<MockHttpSession, String> {

        val admin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val project = createProject(admin, "Settings $name $suffix")
        val projectAdmin = user("admin-$name", null, null)
        val group = this.userGroupRepo.findOneByName("Settings $name $suffix admins")
        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = projectAdmin.id, userGroup = group.id))

        return signedIn(projectAdmin) to project

    }


    private fun createProject(session: MockHttpSession, name: String): String {

        val result = send("POST", "/api/amy/projects", session, projectJson(name))
        assertThat(result).hasStatus(201)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun projectJson(
        name: String,
        filterId: String? = null,
        board: Long = 1,
        triage: String = "Triage",
        backlog: List<String> = listOf("Feature Backlog", "Tech Backlog"),
        done: String = "Done",
        waiting: List<String>? = null
    ): String {

        val filterJson = filterId?.let { "\"$it\"" } ?: "null"
        val waitingJson = waiting?.let { ",\"waitingColumns\":" + it.joinToString(",", "[", "]") { column -> "\"$column\"" } } ?: ""
        return """{"name":"$name","jiraFilterId":$filterJson,"boardId":$board,"triageColumn":"$triage","backlogColumns":${backlog.joinToString(",", "[", "]") { "\"$it\"" }},"doneColumn":"$done"${waitingJson}}"""

    }


    private class Login(val email: String, val id: UUID)


    private fun signedIn(login: Login): MockHttpSession = signedIn(login.email, PASSWORD)


    private fun user(name: String, authority: String?, projectId: String?): Login {

        val email = "$name-$suffix@amy.test"
        val entity = UserEntity.newInstance(
            authorities = listOf(),
            emailAddress = EmailAddress(email),
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            name = name,
            state = UserState.ACTIVE
        )
        this.userRepo.insert(entity)

        if (authority != null && projectId != null) {
            val group = group("$name-group", authority, projectId)
            this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = entity.id, userGroup = group))
        }

        return Login(email, entity.id)

    }


    private fun group(name: String, authority: String, projectId: String): UUID {

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(authority)),
            description = name,
            name = "$name $suffix ${UUID.randomUUID().toString().take(4)}"
        )
        this.userGroupRepo.insert(group)
        this.linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
        return group.id

    }


    companion object {

        const val PASSWORD = "a-settings-password-123"

        const val BUGS_FILTER = "10001"

        const val STORIES_FILTER = "10003"

    }


}

package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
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
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/**
 * Access to a project comes from the user groups linked to it (ADR-0011). Every hand-written project endpoint is asked
 * the same question by each kind of user, and the answers are checked against the rules in one table.
 */
class ProjectAccessBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo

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

    private val mapper = JsonMapper.builder().build()

    private val suffix = UUID.randomUUID().toString().take(8)

    private lateinit var project1: String

    private lateinit var project2: String

    private lateinit var projectAdmin: Persona

    private lateinit var viewer: Persona

    private lateinit var otherAdmin: Persona

    private lateinit var noGroup: Persona

    private lateinit var deactivated: Persona

    private lateinit var sysadmin: MockHttpSession


    @BeforeAll
    fun setUp() {

        if (this.allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            this.allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }

        this.sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        this.project1 = createProject(this.sysadmin, "Access one $suffix")
        this.project2 = createProject(this.sysadmin, "Access two $suffix")

        this.projectAdmin = persona("p1-admin", "AMY_PROJECT_ADMIN", this.project1)
        this.viewer = persona("p1-viewer", "AMY_PROJECT_VIEW", this.project1)
        this.otherAdmin = persona("p2-admin", "AMY_PROJECT_ADMIN", this.project2)
        this.noGroup = persona("no-group", null, null)
        this.deactivated = persona("deactivated", "AMY_PROJECT_ADMIN", this.project1, UserState.DEACTIVATED)

    }


    private class Endpoint(val name: String, val method: String, val uri: String, val body: String?, val okStatus: Int)


    private fun handWrittenEndpoints(project: String, unknown: String) = listOf(
        // First: "create" below makes every persona an admin of a project of their own, which changes who may search
        Endpoint("user search", "GET", "/api/amy/users/search?q=zz", null, 200),
        Endpoint("jira projects", "GET", "/api/amy/jira-projects", null, 200),
        Endpoint("boards", "GET", "/api/amy/boards?projectKeys=LA", null, 200),
        Endpoint("columns", "GET", "/api/amy/boards/1/columns", null, 200),
        Endpoint("scope summary", "POST", "/api/amy/projects/scope-summary", """{"jiraProjectKeys":["LA"]}""", 200),
        Endpoint("my projects", "GET", "/api/amy/projects", null, 200),
        Endpoint("create", "POST", "/api/amy/projects", null, 201),
        Endpoint("chart data of project 1", "GET", "/api/amy/projects/$project/chart-data", null, 200),
        Endpoint("chart data of an unknown project", "GET", "/api/amy/projects/$unknown/chart-data", null, 404),
        Endpoint("settings of project 1", "GET", "/api/amy/projects/$project", null, 200),
        Endpoint("update project 1", "PUT", "/api/amy/projects/$project", projectJson("Access one $suffix"), 200),
        Endpoint("settings of an unknown project", "GET", "/api/amy/projects/$unknown", null, 404),
        Endpoint("update an unknown project", "PUT", "/api/amy/projects/$unknown", projectJson("Nothing $suffix"), 404),
        Endpoint("delete an unknown project", "DELETE", "/api/amy/projects/$unknown", null, 404),
        Endpoint("access of project 1", "GET", "/api/amy/projects/$project/access", null, 200),
        Endpoint("access of an unknown project", "GET", "/api/amy/projects/$unknown/access", null, 404),
        Endpoint("create group on an unknown project", "POST", "/api/amy/projects/$unknown/groups", """{"name":"g","authority":"VIEW"}""", 404),
        Endpoint("remove group on an unknown project", "DELETE", "/api/amy/projects/$unknown/groups/$unknown", null, 404),
        Endpoint("add member on an unknown project", "POST", "/api/amy/projects/$unknown/groups/$unknown/members", """{"userId":"$unknown"}""", 404),
    )


    @Test
    fun `every hand-written project endpoint answers each kind of user as the rules say`() {

        val unknown = UUID.randomUUID().toString()
        val projectScoped = setOf("chart data of project 1")
        val sessions = linkedMapOf(
            "system admin" to this.sysadmin,
            "project admin" to signedIn(this.projectAdmin),
            "viewer" to signedIn(this.viewer),
            "admin of another project" to signedIn(this.otherAdmin),
            "user with no group" to signedIn(this.noGroup),
        )
        // Who may see project 1's chart data; everyone else gets "not found"
        val mayView = setOf("system admin", "project admin", "viewer")
        val adminScoped = setOf("settings of project 1", "update project 1", "access of project 1")
        val mayAdmin = setOf("system admin", "project admin")
        val mayAdminSomething = setOf("system admin", "project admin", "admin of another project")

        for ((who, session) in sessions) {
            for (endpoint in handWrittenEndpoints(this.project1, unknown)) {
                val expected = when {
                    endpoint.name in projectScoped -> if (who in mayView) 200 else 404
                    endpoint.name == "user search" -> if (who in mayAdminSomething) 200 else 403
                    endpoint.name in adminScoped -> if (who in mayAdmin) 200 else if (who == "viewer") 403 else 404
                    else -> endpoint.okStatus
                }
                val result = send(endpoint.method, endpoint.uri, session, endpoint.body ?: createBody(endpoint))
                assertThat(result.response.status).describedAs("$who: ${endpoint.name}").isEqualTo(expected)
            }
        }

        for (endpoint in handWrittenEndpoints(this.project1, unknown)) {
            val result = send(endpoint.method, endpoint.uri, MockHttpSession(), endpoint.body ?: createBody(endpoint))
            assertThat(result.response.status).describedAs("anonymous: ${endpoint.name}").isIn(401, 403)
        }

        // A deactivated user cannot sign in at all
        assertThat(login(this.deactivated.email, PASSWORD).response.status).isEqualTo(423)

    }


    private class Throwaway(val project: String, val group: UUID, val membership: UUID)


    /** A project of its own, with a group (holding one member) on it, so each mutating call has something real to act on. */
    private fun throwaway(who: String, persona: Persona?, spareMember: Persona): Throwaway {

        val project = createProject(this.sysadmin, "Throwaway ${UUID.randomUUID().toString().take(8)} $suffix")
        val target = group("target", "AMY_PROJECT_VIEW", project)
        val membership = join(spareMember, target)
        val authority = when (who) {
            "project admin" -> "AMY_PROJECT_ADMIN"
            "viewer" -> "AMY_PROJECT_VIEW"
            else -> null
        }
        if (persona != null && authority != null) join(persona, group("role", authority, project))
        return Throwaway(project, target, membership)

    }


    @Test
    fun `the project settings and access changes are refused to anyone who may not administer the project, and applied for those who may`() {

        val spare = persona("spare-member", null, null)
        val newcomer = persona("extra-person", null, null)
        val people = linkedMapOf<String, Pair<MockHttpSession, Persona?>>(
            "system admin" to (this.sysadmin to null),
            "project admin" to (signedIn(this.projectAdmin) to this.projectAdmin),
            "viewer" to (signedIn(this.viewer) to this.viewer),
            "admin of another project" to (signedIn(this.otherAdmin) to null),
            "user with no group" to (signedIn(this.noGroup) to null),
        )

        class Case(val name: String, val method: String, val body: () -> String?, val ok: Int, val uri: (Throwaway) -> String)

        val cases = listOf(
            Case("set group authority", "PUT", { """{"authority":"ADMIN"}""" }, 200) { "/api/amy/projects/${it.project}/groups/${it.group}/authority" },
            Case("remove member", "DELETE", { null }, 204) { "/api/amy/projects/${it.project}/groups/${it.group}/members/${it.membership}" },
            Case("create group", "POST", { """{"name":"New group ${UUID.randomUUID()}","authority":"VIEW"}""" }, 201) { "/api/amy/projects/${it.project}/groups" },
            Case("add member", "POST", { """{"userId":"${newcomer.id}"}""" }, 201) { "/api/amy/projects/${it.project}/groups/${it.group}/members" },
            Case("remove group", "DELETE", { null }, 204) { "/api/amy/projects/${it.project}/groups/${it.group}" },
            Case("delete project", "DELETE", { null }, 204) { "/api/amy/projects/${it.project}" },
            Case("read settings", "GET", { null }, 200) { "/api/amy/projects/${it.project}" },
            Case("save settings", "PUT", { projectJson("Renamed $suffix ${UUID.randomUUID().toString().take(6)}") }, 200) { "/api/amy/projects/${it.project}" },
        )

        for (case in cases) {
            for ((who, entry) in people) {
                val (session, persona) = entry
                val t = throwaway(who, persona, spare)
                val expected = when (who) {
                    "system admin", "project admin" -> case.ok
                    "viewer" -> 403
                    else -> 404
                }
                val result = send(case.method, case.uri(t), session, case.body())
                assertThat(result.response.status).describedAs("$who: ${case.name}").isEqualTo(expected)
                if (expected != case.ok) {
                    // A refused call changed nothing: the project, its group and its member are all still there
                    val access = mapper.readTree(send("GET", "/api/amy/projects/${t.project}/access", this.sysadmin).response.contentAsString)
                    val target = access.firstOrNull { it.path("id").asString() == t.group.toString() }
                    assertThat(target).describedAs("$who: ${case.name} left the group alone").isNotNull
                    assertThat(target!!.path("members")).hasSize(1)
                    assertThat(target.path("authority").asString()).isEqualTo("VIEW")
                }
            }

            val t = throwaway("anonymous", null, spare)
            val anonymous = send(case.method, case.uri(t), MockHttpSession(), case.body())
            assertThat(anonymous.response.status).describedAs("anonymous: ${case.name}").isIn(401, 403)
            assertThat(send("GET", "/api/amy/projects/${t.project}", this.sysadmin)).hasStatusOk()
        }

    }


    @Test
    fun `a project the user has no group for looks exactly like one that does not exist`() {

        val session = signedIn(this.noGroup)

        val hidden = send("GET", "/api/amy/projects/${this.project1}/chart-data", session)
        val missing = send("GET", "/api/amy/projects/${UUID.randomUUID()}/chart-data", session)

        assertThat(hidden.response.status).isEqualTo(404)
        assertThat(missing.response.status).isEqualTo(404)
        // Only the echoed request path differs; the answer itself is the same
        val hiddenBody = mapper.readTree(hidden.response.contentAsString)
        val missingBody = mapper.readTree(missing.response.contentAsString)
        assertThat(hiddenBody.path("title")).isEqualTo(missingBody.path("title"))
        assertThat(hiddenBody.path("detail")).isEqualTo(missingBody.path("detail"))
        assertThat(hidden.response.contentAsString).doesNotContain("Access one")

    }


    @Test
    fun `the list holds only reachable projects and says which the user may administer`() {

        assertThat(listed(signedIn(this.projectAdmin))).containsExactly("Access one $suffix" to true)
        assertThat(listed(signedIn(this.viewer))).containsExactly("Access one $suffix" to false)
        assertThat(listed(signedIn(this.noGroup))).isEmpty()
        assertThat(listed(this.sysadmin)).contains("Access one $suffix" to true, "Access two $suffix" to true)

    }


    @Test
    fun `a user who creates a project becomes its admin`() {

        val creator = persona("creator", null, null)
        val session = signedIn(creator)

        val id = createProject(session, "Created by $suffix")

        assertThat(send("GET", "/api/amy/projects/$id/chart-data", session)).hasStatusOk()
        assertThat(listed(session)).containsExactly("Created by $suffix" to true)

    }


    @Test
    fun `access is the union of the groups linked to the project and a group never reaches a project it is not linked to`() {

        val user = persona("union", null, null)
        val viewGroup = group("view-group", "AMY_PROJECT_VIEW", this.project1)
        val adminGroupOnTwo = group("admin-group", "AMY_PROJECT_ADMIN", this.project2)
        join(user, viewGroup)
        join(user, adminGroupOnTwo)

        val session = signedIn(user)

        assertThat(listed(session)).containsExactlyInAnyOrder("Access one $suffix" to false, "Access two $suffix" to true)

        val another = group("second-view-group", "AMY_PROJECT_ADMIN", this.project1)
        join(user, another)

        assertThat(listed(session)).containsExactlyInAnyOrder("Access one $suffix" to true, "Access two $suffix" to true)

    }


    @Test
    fun `project authorities are not in the session but the system admin authority still is`() {

        // The user's own authorities are stripped too, so access only ever comes from a linked group
        val own = persona("own-authority", null, null, ownAuthorities = listOf(Authority("AMY_PROJECT_VIEW"), Authority("AMY_PROJECT_ADMIN")))
        val ownSession = signedIn(own)
        assertThat(send("GET", "/api/amy/projects/${this.project1}/chart-data", ownSession)).hasStatus(404)

        for (session in listOf(ownSession, signedIn(this.projectAdmin), signedIn(this.viewer))) {
            val current = mockMvc.get().uri("/api/current_user").session(session).exchange().response.contentAsString
            assertThat(current).doesNotContain("AMY_PROJECT_VIEW").doesNotContain("AMY_PROJECT_ADMIN")
        }

        val admin = mockMvc.get().uri("/api/current_user").session(this.sysadmin).exchange().response.contentAsString
        assertThat(admin).contains("AMY_SYSADMIN")

    }


    @Test
    fun `a membership change takes effect on the next request without signing out`() {

        val user = persona("joiner", null, null)
        val session = signedIn(user)
        val uri = "/api/amy/projects/${this.project1}/chart-data"

        assertThat(send("GET", uri, session)).hasStatus(404)

        val joined = group("joiner-group", "AMY_PROJECT_VIEW", this.project1)
        val membership = join(user, joined)
        assertThat(send("GET", uri, session)).hasStatusOk()

        this.membershipRepo.deleteByPrimaryKey(membership)
        assertThat(send("GET", uri, session)).hasStatus(404)

    }


    @Test
    fun `the generated administration endpoints stay system admin only`() {

        for (user in listOf(this.projectAdmin, this.viewer, this.noGroup)) {
            val session = signedIn(user)
            assertThat(send("POST", "/api/user-group-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}""")).hasStatus(403)
            assertThat(send("POST", "/api/user-group/create", session, """{"name":"g","authorities":[]}""")).hasStatus(403)
            assertThat(send("POST", "/api/jira-project-allowlist-entry/create", session, """{"jiraProjectKey":"NOPE"}""")).hasStatus(403)
        }

    }


    private fun createBody(endpoint: Endpoint): String? {

        return if (endpoint.name == "create") projectJson("Table ${UUID.randomUUID()}") else null

    }


    private fun listed(session: MockHttpSession): List<Pair<String, Boolean>> {

        val tree = mapper.readTree(send("GET", "/api/amy/projects", session).response.contentAsString)
        val rows = mutableListOf<Pair<String, Boolean>>()
        tree.forEach { rows.add(it.path("name").asString() to it.path("canAdmin").asBoolean()) }
        return rows.filter { it.first.endsWith(suffix) }

    }


    private fun createProject(session: MockHttpSession, name: String): String {

        val result = send("POST", "/api/amy/projects", session, projectJson(name))
        assertThat(result).hasStatus(201)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun projectJson(name: String): String {

        return """{"name":"$name","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""

    }


    private class Persona(val email: String, val id: UUID)


    private fun signedIn(persona: Persona): MockHttpSession = signedIn(persona.email, PASSWORD)


    private fun persona(name: String, authority: String?, projectId: String?, state: UserState = UserState.ACTIVE, ownAuthorities: List<Authority> = listOf()): Persona {

        val email = "$name-$suffix@amy.test"
        val user = UserEntity.newInstance(
            authorities = ownAuthorities,
            emailAddress = EmailAddress(email),
            inviteExpiresTimestamp = null,
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            name = name,
            state = state
        )
        this.userRepo.insert(user)
        val persona = Persona(email, user.id)

        if (authority != null && projectId != null) {
            join(persona, group("$name-group", authority, projectId))
        }

        return persona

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


    private fun join(persona: Persona, group: UUID): UUID {

        val membership = UserGroupMembershipEntity.newInstance(user = persona.id, userGroup = group)
        this.membershipRepo.insert(membership)
        return membership.id

    }


    companion object {

        const val PASSWORD = "an-access-password-123"

    }


}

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
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** The Access section of project settings, through the HTTP API, as different kinds of user. */
class ProjectAccessManagementBlackBoxTest : AbstractBlackBoxTest() {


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

    private lateinit var sysadmin: MockHttpSession


    @BeforeAll
    fun setUp() {

        if (this.allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            this.allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }
        this.sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

    }


    @Test
    fun `the access section lists the linked groups with authority and members, to admins only`() {

        val p = newProject("list")
        val viewer = user("lv")
        join(viewer, group("viewers", "AMY_PROJECT_VIEW", p.id))

        val tree = mapper.readTree(send("GET", "/api/amy/projects/${p.id}/access", p.adminSession).response.contentAsString)

        assertThat(tree.toList().map { it.path("authority").asString() }).containsExactlyInAnyOrder("ADMIN", "VIEW")
        val admins = tree.first { it.path("authority").asString() == "ADMIN" }
        assertThat(admins.path("members").toList().map { it.path("email").asString() }).containsExactly(p.admin.email)
        assertThat(admins.path("editable").asBoolean()).isTrue()

        assertThat(send("GET", "/api/amy/projects/${p.id}/access", signedIn(viewer))).hasStatus(403)
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", signedIn(user("nogroup")))).hasStatus(404)
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", MockHttpSession()).response.status).isIn(401, 403)
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", this.sysadmin)).hasStatusOk()

    }


    @Test
    fun `a project admin creates a group, adds a found user, and that user then sees the dashboard`() {

        val p = newProject("add")
        val newcomer = user("Newcomer Person")
        val newcomerSession = signedIn(newcomer)
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", newcomerSession)).hasStatus(404)

        val created = send("POST", "/api/amy/projects/${p.id}/groups", p.adminSession, """{"name":"Readers $suffix add","authority":"VIEW"}""")
        assertThat(created).hasStatus(201)
        val groupId = mapper.readTree(created.response.contentAsString).path("id").asString()

        val found = mapper.readTree(send("GET", "/api/amy/users/search?q=newcomer", p.adminSession).response.contentAsString)
        assertThat(found).hasSize(1)
        assertThat(found[0].properties().map { it.key }).containsExactlyInAnyOrder("id", "name", "email")
        assertThat(found[0].path("email").asString()).isEqualTo(newcomer.email)

        val byEmail = mapper.readTree(send("GET", "/api/amy/users/search?q=${newcomer.email}", p.adminSession).response.contentAsString)
        assertThat(byEmail).hasSize(1)

        assertThat(send("POST", "/api/amy/projects/${p.id}/groups/$groupId/members", p.adminSession, """{"userId":"${newcomer.id}"}""")).hasStatus(201)
        assertThat(send("POST", "/api/amy/projects/${p.id}/groups/$groupId/members", p.adminSession, """{"userId":"${newcomer.id}"}""")).hasStatus(409)

        // Takes effect on the next request, as a viewer: the dashboard but not the settings
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", newcomerSession)).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", newcomerSession)).hasStatus(403)

    }


    @Test
    fun `user search is for administrators only`() {

        val p = newProject("search")
        val viewer = user("sv")
        join(viewer, group("sviewers", "AMY_PROJECT_VIEW", p.id))

        assertThat(send("GET", "/api/amy/users/search?q=search", p.adminSession)).hasStatusOk()
        assertThat(send("GET", "/api/amy/users/search?q=search", this.sysadmin)).hasStatusOk()
        assertThat(send("GET", "/api/amy/users/search?q=search", signedIn(viewer))).hasStatus(403)
        assertThat(send("GET", "/api/amy/users/search?q=search", signedIn(user("sn")))).hasStatus(403)

    }


    @Test
    fun `a member can be removed and a group switched between view and administer`() {

        val p = newProject("switch")
        val member = user("sw-member")
        val viewGroup = group("sw-view", "AMY_PROJECT_VIEW", p.id)
        val membership = join(member, viewGroup)
        val session = signedIn(member)
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", session)).hasStatus(403)

        assertThat(send("PUT", "/api/amy/projects/${p.id}/groups/$viewGroup/authority", p.adminSession, """{"authority":"ADMIN"}""")).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", session)).hasStatusOk()

        assertThat(send("PUT", "/api/amy/projects/${p.id}/groups/$viewGroup/authority", p.adminSession, """{"authority":"VIEW"}""")).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects/${p.id}/access", session)).hasStatus(403)

        assertThat(send("DELETE", "/api/amy/projects/${p.id}/groups/$viewGroup/members/$membership", p.adminSession)).hasStatus(204)
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", session)).hasStatus(404)

    }


    @Test
    fun `removing an exclusive group deletes the group, its memberships and its link`() {

        val p = newProject("remove")
        val member = user("rm-member")
        val doomed = group("rm-doomed", "AMY_PROJECT_VIEW", p.id)
        join(member, doomed)

        assertThat(send("DELETE", "/api/amy/projects/${p.id}/groups/$doomed", p.adminSession)).hasStatus(204)

        assertThat(this.userGroupRepo.findByPrimaryKeyOrNull(doomed)).isNull()
        assertThat(this.membershipRepo.findByUserGroup(doomed)).isEmpty()
        assertThat(this.linkRepo.findByUserGroup(doomed)).isEmpty()
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", signedIn(member))).hasStatus(404)

    }


    @Test
    fun `a group linked to another project is read-only for a project admin and editable by a system admin`() {

        val p = newProject("shared")
        val other = newProject("shared-other")
        val member = user("sh-member")
        val shared = group("sh-shared", "AMY_PROJECT_VIEW", p.id)
        this.linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(other.id), userGroup = shared))
        val membership = join(member, shared)
        val someone = user("sh-someone")

        val listed = mapper.readTree(send("GET", "/api/amy/projects/${p.id}/access", p.adminSession).response.contentAsString)
            .first { it.path("id").asString() == shared.toString() }
        assertThat(listed.path("editable").asBoolean()).isFalse()
        assertThat(listed.path("linkedToOtherProjects").asBoolean()).isTrue()

        val base = "/api/amy/projects/${p.id}/groups/$shared"
        assertThat(send("POST", "$base/members", p.adminSession, """{"userId":"${someone.id}"}""")).hasStatus(403)
        assertThat(send("DELETE", "$base/members/$membership", p.adminSession)).hasStatus(403)
        assertThat(send("PUT", "$base/authority", p.adminSession, """{"authority":"ADMIN"}""")).hasStatus(403)
        assertThat(send("DELETE", base, p.adminSession)).hasStatus(403)
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", signedIn(member))).hasStatusOk()

        assertThat(send("POST", "$base/members", this.sysadmin, """{"userId":"${someone.id}"}""")).hasStatus(201)
        assertThat(send("PUT", "$base/authority", this.sysadmin, """{"authority":"ADMIN"}""")).hasStatusOk()
        // A system admin removing a shared group only unlinks it from this project
        assertThat(send("DELETE", base, this.sysadmin)).hasStatus(204)
        assertThat(this.userGroupRepo.findByPrimaryKeyOrNull(shared)).isNotNull()
        assertThat(this.linkRepo.findByUserGroup(shared).map { it.amyProject.toString() }).containsExactly(other.id)

    }


    @Test
    fun `a group carrying the system admin authority is flagged as such and read-only for a project admin`() {

        val p = newProject("sysflag")
        val boss = group("sf-boss", "AMY_SYSADMIN", p.id)
        join(user("sf-member"), boss)

        fun listed(session: MockHttpSession) = mapper.readTree(send("GET", "/api/amy/projects/${p.id}/access", session).response.contentAsString)

        val forProjectAdmin = listed(p.adminSession).first { it.path("id").asString() == boss.toString() }
        assertThat(forProjectAdmin.path("systemAdminGroup").asBoolean()).isTrue()
        assertThat(forProjectAdmin.path("editable").asBoolean()).isFalse()

        val ordinary = listed(p.adminSession).first { it.path("id").asString() == p.adminGroup.toString() }
        assertThat(ordinary.path("systemAdminGroup").asBoolean()).isFalse()

        assertThat(listed(this.sysadmin).first { it.path("id").asString() == boss.toString() }.path("systemAdminGroup").asBoolean()).isTrue()

    }


    @Test
    fun `a project admin cannot grant the system admin authority or create users`() {

        val p = newProject("escalate")
        val g = group("es-group", "AMY_PROJECT_VIEW", p.id)

        assertThat(send("POST", "/api/amy/projects/${p.id}/groups", p.adminSession, """{"name":"Boss $suffix","authority":"AMY_SYSADMIN"}""")).hasStatus(400)
        assertThat(send("PUT", "/api/amy/projects/${p.id}/groups/$g/authority", p.adminSession, """{"authority":"AMY_SYSADMIN"}""")).hasStatus(400)
        assertThat(this.userGroupRepo.findByPrimaryKeyOrNull(g)!!.authorities.map { it.value }).containsExactly("AMY_PROJECT_VIEW")

        // The generated user-creation endpoint stays system admin only
        assertThat(send("POST", "/api/user/create", p.adminSession, """{"emailAddress":"x@amy.test","name":"X","authorities":[]}""")).hasStatus(403)

    }


    @Test
    fun `a duplicate group name is refused with a clear message`() {

        val p = newProject("dup")
        val body = """{"name":"Same name $suffix","authority":"VIEW"}"""

        assertThat(send("POST", "/api/amy/projects/${p.id}/groups", p.adminSession, body)).hasStatus(201)
        val again = send("POST", "/api/amy/projects/${p.id}/groups", p.adminSession, body)

        assertThat(again).hasStatus(409)
        assertThat(again.response.contentAsString).contains("already exists")

    }


    @Test
    fun `the last-admin rule refuses each operation that would orphan the project and says what to do first`() {

        val p = newProject("last")
        val adminGroup = p.adminGroup
        val adminMembership = this.membershipRepo.findByUserGroup(adminGroup).single().id
        val base = "/api/amy/projects/${p.id}/groups/$adminGroup"

        val removeMember = send("DELETE", "$base/members/$adminMembership", p.adminSession)
        assertThat(removeMember).hasStatus(409)
        assertThat(removeMember.response.contentAsString).contains("Add another administrator first")
        assertThat(send("PUT", "$base/authority", p.adminSession, """{"authority":"VIEW"}""")).hasStatus(409)
        assertThat(send("DELETE", base, p.adminSession)).hasStatus(409)

        // Nothing changed
        assertThat(this.membershipRepo.findByUserGroup(adminGroup)).hasSize(1)
        assertThat(this.userGroupRepo.findByPrimaryKeyOrNull(adminGroup)!!.authorities.map { it.value }).containsExactly("AMY_PROJECT_ADMIN")

        // An admin group with no member does not help
        group("last-empty", "AMY_PROJECT_ADMIN", p.id)
        assertThat(send("DELETE", "$base/members/$adminMembership", p.adminSession)).hasStatus(409)

    }


    @Test
    fun `the same operations are allowed when another admin group with a member exists`() {

        val p = newProject("spare")
        val second = user("sp-second")
        val secondGroup = group("sp-admins", "AMY_PROJECT_ADMIN", p.id)
        join(second, secondGroup)
        val adminMembership = this.membershipRepo.findByUserGroup(p.adminGroup).single().id

        // The first admin can now be removed from their group, and the group demoted, then deleted
        assertThat(send("DELETE", "/api/amy/projects/${p.id}/groups/${p.adminGroup}/members/$adminMembership", p.adminSession)).hasStatus(204)

        val secondSession = signedIn(second)
        assertThat(send("PUT", "/api/amy/projects/${p.id}/groups/${p.adminGroup}/authority", secondSession, """{"authority":"VIEW"}""")).hasStatusOk()
        assertThat(send("DELETE", "/api/amy/projects/${p.id}/groups/${p.adminGroup}", secondSession)).hasStatus(204)

        // ...but the second is now the last
        assertThat(send("DELETE", "/api/amy/projects/${p.id}/groups/$secondGroup", secondSession)).hasStatus(409)

    }


    @Test
    fun `an invited or deactivated member of a spare admin group does not count, an active one does`() {

        val p = newProject("active-only")
        val adminMembership = this.membershipRepo.findByUserGroup(p.adminGroup).single().id
        val spare = group("ao-admins", "AMY_PROJECT_ADMIN", p.id)
        val later = user("ao-later")
        join(later, spare)
        val remove = "/api/amy/projects/${p.id}/groups/${p.adminGroup}/members/$adminMembership"

        for (state in listOf(UserState.INVITED, UserState.DEACTIVATED)) {
            setState(later.id, state)
            val refused = send("DELETE", remove, p.adminSession)
            assertThat(refused).hasStatus(409)
            assertThat(refused.response.contentAsString).contains("Add another administrator first")
        }

        setState(later.id, UserState.ACTIVE)
        assertThat(send("DELETE", remove, p.adminSession)).hasStatus(204)

    }


    private fun setState(id: UUID, state: UserState) {

        val user = this.userRepo.findByPrimaryKey(id)
        this.userRepo.setFields(org.maiaframework.amy.user.UserEntityUpdater.forPrimaryKey(user.id, user.version) { state(state) })

    }


    private class Person(val email: String, val id: UUID)

    private class TestProject(val id: String, val adminGroup: UUID, val admin: Person, val adminSession: MockHttpSession)


    private fun newProject(name: String): TestProject {

        val admin = user("$name-admin")
        val session = signedIn(admin)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Access $name $suffix","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertThat(created).hasStatus(201)
        val id = mapper.readTree(created.response.contentAsString).path("id").asString()
        val adminGroup = this.linkRepo.findByAmyProject(UUID.fromString(id)).single().userGroup
        return TestProject(id, adminGroup, admin, session)

    }


    private fun signedIn(person: Person): MockHttpSession = signedIn(person.email, PASSWORD)


    private fun user(name: String): Person {

        val email = "${name.replace(' ', '.')}-$suffix-${UUID.randomUUID().toString().take(4)}@amy.test".lowercase()
        val user = UserEntity.newInstance(
            authorities = listOf(),
            emailAddress = EmailAddress(email),
            inviteExpiresTimestamp = null,
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            name = name,
            state = UserState.ACTIVE
        )
        this.userRepo.insert(user)
        return Person(email, user.id)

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


    private fun join(person: Person, group: UUID): UUID {

        val membership = UserGroupMembershipEntity.newInstance(user = person.id, userGroup = group)
        this.membershipRepo.insert(membership)
        return membership.id

    }


    companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}

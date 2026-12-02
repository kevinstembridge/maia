package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.project.GroupProjectLinkEntity
import org.maiaframework.amy.project.GroupProjectLinkRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserEntityUpdater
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
 * The system admin's generated Admin-screen endpoints: they create and delete memberships and links, and still obey the
 * last-admin rule, and they stay closed to everyone who is not a system admin.
 */
class AdminAccessBlackBoxTest : AbstractBlackBoxTest() {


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
    fun `a system admin adds a user to any group and links any group to any project`() {

        val p = newProject("create")
        val loner = group("loner", "AMY_PROJECT_VIEW", null)
        val newcomer = user("create-joiner")

        assertThat(send("POST", "/api/user-group-membership/create", this.sysadmin, """{"user":"${newcomer.id}","userGroup":"$loner"}""")).hasStatus(201)
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", signedIn(newcomer))).hasStatus(404)

        assertThat(send("POST", "/api/group-project-link/create", this.sysadmin, """{"userGroup":"$loner","amyProject":"${p.id}"}""")).hasStatus(201)
        assertThat(send("GET", "/api/amy/projects/${p.id}/chart-data", signedIn(newcomer))).hasStatusOk()

    }


    @Test
    fun `deleting the last administrator's membership or link is refused with an explanation, and allowed with a spare`() {

        val p = newProject("del")
        val membership = this.membershipRepo.findByUserGroup(p.adminGroup).single().id
        val link = this.linkRepo.findByAmyProject(UUID.fromString(p.id)).single().id

        val noMembership = send("DELETE", "/api/user-group-membership/$membership", this.sysadmin)
        assertThat(noMembership).hasStatus(409)
        assertThat(noMembership.response.contentAsString).contains("Add another administrator first")
        assertThat(send("DELETE", "/api/group-project-link/$link", this.sysadmin)).hasStatus(409)
        assertThat(this.membershipRepo.findByPrimaryKeyOrNull(membership)).isNotNull()
        assertThat(this.linkRepo.findByPrimaryKeyOrNull(link)).isNotNull()

        val spareGroup = group("spare", "AMY_PROJECT_ADMIN", p.id)
        // An admin group without a member does not count
        assertThat(send("DELETE", "/api/user-group-membership/$membership", this.sysadmin)).hasStatus(409)
        join(user("del-spare"), spareGroup)

        assertThat(send("DELETE", "/api/user-group-membership/$membership", this.sysadmin)).hasStatus(200)
        // The spare group still has its member, so the link of the original admin group can go
        assertThat(send("DELETE", "/api/group-project-link/$link", this.sysadmin)).hasStatus(200)

    }


    @Test
    fun `only active members count toward the last-admin rule`() {

        val p = newProject("active-only")
        val membership = this.membershipRepo.findByUserGroup(p.adminGroup).single().id
        val spareGroup = group("spare-active", "AMY_PROJECT_ADMIN", p.id)
        val invited = user("not-yet-active")
        val record = this.userRepo.findByPrimaryKey(invited.id)
        this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(record.id, record.version) { state(UserState.INVITED) })
        join(invited, spareGroup)

        // An invited member of the spare administering group does not count
        assertThat(send("DELETE", "/api/user-group-membership/$membership", this.sysadmin)).hasStatus(409)

        // Once they have joined, they do
        val joined = this.userRepo.findByPrimaryKey(invited.id)
        this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(joined.id, joined.version) { state(UserState.ACTIVE) })
        assertThat(send("DELETE", "/api/user-group-membership/$membership", this.sysadmin)).hasStatus(200)

    }


    @Test
    fun `updating a group or link through the Admin screens cannot orphan a project either`() {

        val p = newProject("upd")
        val group = this.userGroupRepo.findByPrimaryKey(p.adminGroup)
        val link = this.linkRepo.findByAmyProject(UUID.fromString(p.id)).single()
        val other = newProject("upd-other")

        // Demoting the last admin group
        val demote = send("PUT", "/api/user-group/inline/authorities", this.sysadmin, """{"id":"${group.id}","version":${group.version},"authorities":["AMY_PROJECT_VIEW"]}""")
        assertThat(demote).hasStatus(409)

        // The full edit form: emptying the members, dropping the link and demoting are each refused
        val member = this.membershipRepo.findByUserGroup(group.id).single().user
        fun edit(authority: String, members: List<UUID>, projects: List<String>) = send(
            "PUT", "/api/user-group/update", this.sysadmin,
            """{"id":"${group.id}","version":${group.version},"name":"${group.name}","description":null,"authorities":["$authority"],""" +
                """"userEntityIds":${members.map { "\"$it\"" }},"amyProjectEntityIds":${projects.map { "\"$it\"" }}}"""
        )
        assertThat(edit("AMY_PROJECT_ADMIN", emptyList(), listOf(p.id))).hasStatus(409)
        assertThat(edit("AMY_PROJECT_ADMIN", listOf(member), emptyList())).hasStatus(409)
        assertThat(edit("AMY_PROJECT_VIEW", listOf(member), listOf(p.id))).hasStatus(409)
        assertThat(this.membershipRepo.findByUserGroup(group.id)).hasSize(1)
        assertThat(this.linkRepo.findByAmyProject(UUID.fromString(p.id))).hasSize(1)

        // Moving the link to another project
        val move = send("PUT", "/api/group-project-link/inline/amy-project", this.sysadmin, """{"id":"${link.id}","version":${link.version},"amyProject":"${other.id}"}""")
        assertThat(move).hasStatus(409)

        // An edit that keeps the project administered goes through
        assertThat(edit("AMY_PROJECT_ADMIN", listOf(member), listOf(p.id, other.id))).hasStatusOk()
        assertThat(this.linkRepo.findByUserGroup(group.id)).hasSize(2)

    }


    @Test
    fun `only a system admin can give a group the system admin authority`() {

        val p = newProject("sysadmin")
        val g = group("target", "AMY_PROJECT_VIEW", p.id)
        val version = this.userGroupRepo.findByPrimaryKey(g).version
        val body = """{"id":"$g","version":$version,"authorities":["AMY_SYSADMIN"]}"""

        assertThat(send("PUT", "/api/user-group/inline/authorities", p.adminSession, body)).hasStatus(403)
        assertThat(send("PUT", "/api/amy/projects/${p.id}/groups/$g/authority", p.adminSession, """{"authority":"AMY_SYSADMIN"}""")).hasStatus(400)
        assertThat(this.userGroupRepo.findByPrimaryKey(g).authorities.map { it.value }).containsExactly("AMY_PROJECT_VIEW")

        assertThat(send("PUT", "/api/user-group/inline/authorities", this.sysadmin, body)).hasStatusOk()

    }


    @Test
    fun `the generated Admin endpoints are refused to everyone who is not a system admin`() {

        val p = newProject("refused")
        val viewer = user("refused-viewer")
        join(viewer, group("refused-viewers", "AMY_PROJECT_VIEW", p.id))
        val membership = this.membershipRepo.findByUserGroup(p.adminGroup).single().id
        val link = this.linkRepo.findByUserGroup(p.adminGroup).single().id

        listOf(p.adminSession, signedIn(viewer), signedIn(user("refused-nobody"))).forEach { session ->
            assertThat(send("POST", "/api/user-group-membership/create", session, """{"user":"${viewer.id}","userGroup":"${p.adminGroup}"}""")).hasStatus(403)
            assertThat(send("POST", "/api/group-project-link/create", session, """{"userGroup":"${p.adminGroup}","amyProject":"${p.id}"}""")).hasStatus(403)
            assertThat(send("DELETE", "/api/user-group-membership/$membership", session)).hasStatus(403)
            assertThat(send("DELETE", "/api/group-project-link/$link", session)).hasStatus(403)
        }
        assertThat(send("DELETE", "/api/group-project-link/$link", MockHttpSession()).response.status).isIn(401, 403)

    }


    private class Person(val email: String, val id: UUID)

    private class TestProject(val id: String, val adminGroup: UUID, val adminSession: MockHttpSession)


    private fun newProject(name: String): TestProject {

        val admin = user("$name-admin")
        val session = signedIn(admin.email, PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Admin $name $suffix","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertThat(created).hasStatus(201)
        val id = mapper.readTree(created.response.contentAsString).path("id").asString()
        return TestProject(id, this.linkRepo.findByAmyProject(UUID.fromString(id)).single().userGroup, session)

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


    private fun group(name: String, authority: String, projectId: String?): UUID {

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(authority)),
            description = name,
            name = "$name $suffix ${UUID.randomUUID().toString().take(4)}"
        )
        this.userGroupRepo.insert(group)
        if (projectId != null) {
            this.linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
        }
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

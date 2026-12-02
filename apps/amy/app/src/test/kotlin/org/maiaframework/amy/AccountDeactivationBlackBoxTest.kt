package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.project.GroupProjectLinkEntity
import org.maiaframework.amy.project.GroupProjectLinkRepo
import org.maiaframework.amy.user.InvitationEntityFilters
import org.maiaframework.amy.user.InvitationRepo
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


/** Deactivating a user: what it does, what it refuses, and the active-members-only last-admin rule, seen from outside. */
class AccountDeactivationBlackBoxTest : AbstractBlackBoxTest() {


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
    private lateinit var invitationRepo: InvitationRepo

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
    fun `deactivating an active user keeps their name and memberships, refuses login and ends their open session`() {

        val person = user("Leaver", UserState.ACTIVE)
        val group = group("leavers", "AMY_PROJECT_VIEW")
        join(person, group)
        val session = signedIn(person.email, PASSWORD)
        assertThat(send("GET", "/api/amy/projects", session)).hasStatusOk()

        val result = deactivate(person.id)

        assertThat(result).hasStatus(204)
        val after = this.userRepo.findByPrimaryKey(person.id)
        assertThat(after.state).isEqualTo(UserState.DEACTIVATED)
        assertThat(after.name).isEqualTo("Leaver")
        assertThat(this.membershipRepo.findByUser(person.id)).hasSize(1)
        assertThat(login(person.email, PASSWORD)).hasStatus(423)
        assertThat(send("GET", "/api/amy/projects", session).response.status).isIn(401, 403)
        assertThat(send("GET", "/api/amy/projects", this.sysadmin)).hasStatusOk()

    }


    @Test
    fun `deactivating an invited user kills the invite link and clears its expiry`() {

        val email = "invited-leaver.$suffix@amy.test"
        assertThat(send("POST", "/api/amy/admin/users/invite", this.sysadmin, """{"name":"Never Joined","emailAddress":"$email"}""")).hasStatus(201)
        val id = this.userRepo.findOneByEmailAddress(EmailAddress(email)).id
        val token = tokenEmailedTo(email)

        assertThat(deactivate(id)).hasStatus(204)

        val after = this.userRepo.findByPrimaryKey(id)
        assertThat(after.state).isEqualTo(UserState.DEACTIVATED)
        assertThat(after.inviteExpiresTimestamp).isNull()
        assertThat(this.invitationRepo.findAllBy(InvitationEntityFilters().user `eq` id).all { it.usedTimestamp != null }).isTrue()
        assertThat(send("POST", "/api/amy/open/set-password/check", MockHttpSession(), """{"token":"$token"}""")).hasStatus(410)

    }


    @Test
    fun `an already deactivated or unknown user is refused`() {

        val gone = user("Already Gone", UserState.DEACTIVATED)

        assertThat(deactivate(gone.id)).hasStatus(400)
        assertThat(deactivate(UUID.randomUUID())).hasStatus(404)

    }


    @Test
    fun `only a system admin may deactivate`() {

        val target = user("Protected", UserState.ACTIVE)
        val projectAdmin = newProject("only-sysadmin")
        val viewer = user("Viewer", UserState.ACTIVE)
        join(viewer, group("viewers", "AMY_PROJECT_VIEW", projectAdmin.id))
        val nobody = user("Nobody", UserState.ACTIVE)

        listOf(projectAdmin.session, signedIn(viewer.email, PASSWORD), signedIn(nobody.email, PASSWORD)).forEach {
            assertThat(send("POST", "/api/amy/admin/users/${target.id}/deactivate", it)).hasStatus(403)
        }
        assertThat(send("POST", "/api/amy/admin/users/${target.id}/deactivate", MockHttpSession()).response.status).isIn(401, 403)
        assertThat(this.userRepo.findByPrimaryKey(target.id).state).isEqualTo(UserState.ACTIVE)

    }


    @Test
    fun `a system admin cannot deactivate themselves`() {

        val me = user("Self", UserState.ACTIVE, AMY_SYSADMIN)
        val session = signedIn(me.email, PASSWORD)

        val result = send("POST", "/api/amy/admin/users/${me.id}/deactivate", session)

        assertThat(result).hasStatus(409)
        assertThat(result.response.contentAsString).contains("yourself")
        assertThat(this.userRepo.findByPrimaryKey(me.id).state).isEqualTo(UserState.ACTIVE)

    }


    @Test
    fun `the last active system admin cannot be deactivated, directly or through a group, and can when another exists`() {

        val actor = user("Actor", UserState.ACTIVE, AMY_SYSADMIN)
        val actorSession = signedIn(actor.email, PASSWORD)
        val direct = user("Direct Admin", UserState.ACTIVE, AMY_SYSADMIN)
        val viaGroup = user("Group Admin", UserState.ACTIVE)
        join(viaGroup, group("sysadmins", AMY_SYSADMIN))

        // The actor's open session keeps its authority (as in slice 3) while the database no longer says they hold it
        val others = activeSystemAdmins().filter { it != actor.id }
        try {
            setState(actor.id, authorities = emptyList())
            (others - setOf(direct.id, viaGroup.id)).forEach { setState(it, state = UserState.DEACTIVATED) }

            // Two active holders left: either can go
            assertThat(send("POST", "/api/amy/admin/users/${direct.id}/deactivate", actorSession)).hasStatus(204)

            // One left, through a group
            val refused = send("POST", "/api/amy/admin/users/${viaGroup.id}/deactivate", actorSession)
            assertThat(refused).hasStatus(409)
            assertThat(refused.response.contentAsString).contains("system admin")
            assertThat(this.userRepo.findByPrimaryKey(viaGroup.id).state).isEqualTo(UserState.ACTIVE)
        } finally {
            (others - setOf(direct.id, viaGroup.id)).forEach { setState(it, state = UserState.ACTIVE) }
        }

    }


    @Test
    fun `deactivating the only active administrator of a project is refused, and allowed once another active administrator exists`() {

        val p = newProject("sole")
        val creator = this.membershipRepo.findByUserGroup(p.adminGroup).single().user

        val refused = deactivate(creator)
        assertThat(refused).hasStatus(409)
        assertThat(refused.response.contentAsString).contains("Add another administrator first")
        assertThat(this.userRepo.findByPrimaryKey(creator).state).isEqualTo(UserState.ACTIVE)

        // An invited administrator does not count yet
        val invitedAdmin = user("Invited Admin", UserState.INVITED)
        join(invitedAdmin, p.adminGroup)
        assertThat(deactivate(creator)).hasStatus(409)

        // ...but once active, they do
        setState(invitedAdmin.id, state = UserState.ACTIVE)
        assertThat(deactivate(creator)).hasStatus(204)
        assertThat(this.userRepo.findByPrimaryKey(creator).state).isEqualTo(UserState.DEACTIVATED)

    }


    @Test
    fun `a project that already has no active administrator does not block deactivating an unrelated member`() {

        val p = newProject("orphan")
        val lone = user("Lone Viewer", UserState.ACTIVE)
        join(lone, group("orphan-viewers", "AMY_PROJECT_VIEW", p.id))
        // The project's only administrator becomes deactivated by other means, so it is already without one
        setState(this.membershipRepo.findByUserGroup(p.adminGroup).single().user, state = UserState.DEACTIVATED)

        assertThat(deactivate(lone.id)).hasStatus(204)

    }


    private class Person(val email: String, val id: UUID)

    private class TestProject(val id: String, val adminGroup: UUID, val session: MockHttpSession)


    private fun deactivate(id: UUID) = send("POST", "/api/amy/admin/users/$id/deactivate", this.sysadmin)


    private fun activeSystemAdmins(): List<UUID> {

        val groupAdmins = this.userGroupRepo.findAllAsSequence()
            .filter { g -> g.authorities.any { it.value == AMY_SYSADMIN } }
            .flatMap { this.membershipRepo.findByUserGroup(it.id) }
            .map { it.user }
            .toSet()

        return this.userRepo.findAllAsSequence()
            .filter { it.state == UserState.ACTIVE && (it.id in groupAdmins || it.authorities.any { a -> a.value == AMY_SYSADMIN }) }
            .map { it.id }
            .toList()

    }


    private fun setState(id: UUID, state: UserState? = null, authorities: List<Authority>? = null) {

        val user = this.userRepo.findByPrimaryKey(id)
        this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
            if (state != null) state(state)
            if (authorities != null) authorities(authorities)
        })

    }


    private fun newProject(name: String): TestProject {

        val admin = user("$name-admin", UserState.ACTIVE)
        val session = signedIn(admin.email, PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Deactivate $name $suffix","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertThat(created).hasStatus(201)
        val id = mapper.readTree(created.response.contentAsString).path("id").asString()
        return TestProject(id, this.linkRepo.findByAmyProject(UUID.fromString(id)).single().userGroup, session)

    }


    private fun user(name: String, state: UserState, vararg authorities: String): Person {

        val email = "${name.replace(' ', '.')}-$suffix-${UUID.randomUUID().toString().take(4)}@amy.test".lowercase()
        val user = UserEntity.newInstance(
            authorities = authorities.map { Authority(it) },
            emailAddress = EmailAddress(email),
            inviteExpiresTimestamp = null,
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            name = name,
            state = state
        )
        this.userRepo.insert(user)
        return Person(email, user.id)

    }


    private fun group(name: String, authority: String, projectId: String? = null): UUID {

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


    private fun join(person: Person, group: UUID) {

        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = person.id, userGroup = group))

    }


    private companion object {

        const val PASSWORD = "a-black-box-password-123"

        const val AMY_SYSADMIN = "AMY_SYSADMIN"

    }


}

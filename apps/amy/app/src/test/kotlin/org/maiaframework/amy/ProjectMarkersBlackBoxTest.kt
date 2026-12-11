package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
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


/** Reading and saving a project's date markers through the HTTP API, as different kinds of user. */
class ProjectMarkersBlackBoxTest : AbstractBlackBoxTest() {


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


    @Test
    fun `a project with no markers returns none`() {

        val project = createProject("none")

        assertThat(labels(get(project, signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)))).isEmpty()

    }


    @Test
    fun `saving replaces the project's markers and returns them earliest first, leaving other projects alone`() {

        val project = createProject("replace")
        val other = createProject("replace-other")
        val admin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(put(other, admin, markers("2026-07-01" to "Other project"))).hasStatusOk()

        val first = put(project, admin, markers("2026-09-15" to "Code freeze", "2026-08-01" to "Kick-off"))
        assertThat(first).hasStatusOk()
        assertThat(labels(first)).containsExactly("2026-08-01 Kick-off", "2026-09-15 Code freeze")

        assertThat(labels(put(project, admin, markers("2026-10-01" to "Launch")))).containsExactly("2026-10-01 Launch")
        assertThat(labels(get(project, admin))).containsExactly("2026-10-01 Launch")
        assertThat(labels(get(other, admin))).containsExactly("2026-07-01 Other project")

        assertThat(labels(put(project, admin, markers()))).isEmpty()

    }


    @Test
    fun `a marker with no label, a bad date or a missing date is refused and nothing changes`() {

        val project = createProject("invalid")
        val admin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        put(project, admin, markers("2026-08-01" to "Kept"))

        listOf(
            markers("2026-08-02" to "  "),
            markers("31/12/2026" to "Wrong format"),
            markers("" to "No date"),
            """{"markers":[{"label":"No date field"}]}""",
            """{}""",
        ).forEach { body ->
            val result = put(project, admin, body)
            assertThat(result.response.status).`as`(body).isEqualTo(400)
            assertThat(labels(get(project, admin))).`as`(body).containsExactly("2026-08-01 Kept")
        }

    }


    @Test
    fun `a viewer can read the markers but only an admin can change them`() {

        val project = createProject("access")
        put(project, signedIn(ADMIN_EMAIL, ADMIN_PASSWORD), markers("2026-08-01" to "Kick-off"))
        val viewer = signedIn(user("viewer-markers", "AMY_PROJECT_VIEW", project))
        val stranger = signedIn(user("stranger-markers", null, null))

        assertThat(labels(get(project, viewer))).containsExactly("2026-08-01 Kick-off")
        assertThat(put(project, viewer, markers("2026-09-01" to "Nope")).response.status).isEqualTo(403)
        assertThat(get(project, stranger).response.status).isNotEqualTo(200)

    }


    private fun get(project: String, session: MockHttpSession) = send("GET", "/api/amy/projects/$project/markers", session)


    private fun put(project: String, session: MockHttpSession, body: String) = send("PUT", "/api/amy/projects/$project/markers", session, body)


    private fun markers(vararg rows: Pair<String, String>): String =
        """{"markers":[${rows.joinToString(",") { """{"date":"${it.first}","label":"${it.second}"}""" }}]}"""


    private fun labels(result: org.springframework.test.web.servlet.assertj.MvcTestResult): List<String> {

        val out = mutableListOf<String>()
        mapper.readTree(result.response.contentAsString).path("markers").forEach { out.add(it.path("date").asString() + " " + it.path("label").asString()) }
        return out

    }


    private fun createProject(name: String): String {

        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val body = """{"name":"Markers $name $suffix","jiraFilterId":null,"boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        val result = send("POST", "/api/amy/projects", sysadmin, body)
        assertThat(result).hasStatus(201)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun signedIn(email: Pair<String, String>): MockHttpSession = signedIn(email.first, email.second)


    private fun user(name: String, authority: String?, projectId: String?): Pair<String, String> {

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
            val group = UserGroupEntity.newInstance(
                authorities = listOf(Authority(authority)),
                description = name,
                name = "$name $suffix"
            )
            this.userGroupRepo.insert(group)
            this.linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
            this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = entity.id, userGroup = group.id))
        }

        return email to PASSWORD

    }


    companion object {

        const val PASSWORD = "a-project-marker-password-123"

    }


}

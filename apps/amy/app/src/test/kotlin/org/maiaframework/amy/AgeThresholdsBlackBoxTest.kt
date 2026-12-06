package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.project.AgeThresholdEntity
import org.maiaframework.amy.project.AgeThresholdRepo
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


/** Reading a project's Age thresholds through the HTTP API, as different kinds of user. */
class AgeThresholdsBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var linkRepo: GroupProjectLinkRepo

    @Autowired
    private lateinit var ageThresholdRepo: AgeThresholdRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private val mapper = JsonMapper.builder().build()

    private val suffix = UUID.randomUUID().toString().take(8)


    @Test
    fun `a project with nothing stored returns no rows and the defaults 5, 10 and 15`() {

        val project = createProject("defaults")
        val viewer = signedIn(user("viewer-defaults", "AMY_PROJECT_VIEW", project))

        val result = send("GET", "/api/amy/projects/$project/age-thresholds", viewer)

        assertThat(result).hasStatusOk()
        val tree = mapper.readTree(result.response.contentAsString)
        assertThat(tree.path("thresholds").size()).isZero()
        assertThat(tree.path("defaults").path("warningDays").asInt()).isEqualTo(5)
        assertThat(tree.path("defaults").path("overdueDays").asInt()).isEqualTo(10)
        assertThat(tree.path("defaults").path("criticalDays").asInt()).isEqualTo(15)

    }


    @Test
    fun `stored rows are returned beside the defaults, including rows for columns that are not plotted`() {

        val project = createProject("stored")
        val other = createProject("stored-other")
        store(project, "In Review", 2, 4, 6)
        store(project, "Long Gone Column", 7, 8, 9)
        store(other, "In Review", 20, 30, 40)
        val viewer = signedIn(user("viewer-stored", "AMY_PROJECT_VIEW", project))

        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project/age-thresholds", viewer).response.contentAsString)

        val rows = tree.path("thresholds").associate { it.path("columnName").asString() to Triple(it.path("warningDays").asInt(), it.path("overdueDays").asInt(), it.path("criticalDays").asInt()) }
        // Which columns are plotted is the chart's business (it needs Jira); the server hands over everything stored for this project only
        assertThat(rows).containsOnlyKeys("In Review", "Long Gone Column")
        assertThat(rows["In Review"]).isEqualTo(Triple(2, 4, 6))
        assertThat(tree.path("defaults").path("warningDays").asInt()).isEqualTo(5)

    }


    @Test
    fun `a project admin and a system admin may read, a user with no access is refused`() {

        val project = createProject("access")
        val admin = signedIn(user("admin-access", "AMY_PROJECT_ADMIN", project))
        val outsider = signedIn(user("outsider-access", null, null))
        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("GET", "/api/amy/projects/$project/age-thresholds", admin)).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects/$project/age-thresholds", sysadmin)).hasStatusOk()
        assertThat(send("GET", "/api/amy/projects/$project/age-thresholds", outsider).response.status).isEqualTo(404)
        assertThat(send("GET", "/api/amy/projects/${UUID.randomUUID()}/age-thresholds", outsider).response.status).isEqualTo(404)

    }


    @Test
    fun `an unauthenticated request is refused`() {

        val project = createProject("anonymous")

        assertThat(mockMvc.get().uri("/api/amy/projects/$project/age-thresholds").exchange().response.status).isIn(401, 403)

    }


    @Test
    fun `deleting a project deletes its thresholds`() {

        val project = createProject("delete")
        store(project, "In Review", 1, 2, 3)

        assertThat(send("DELETE", "/api/amy/projects/$project", signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)).response.status).isEqualTo(204)

        assertThat(this.ageThresholdRepo.findAllAsSequence().none { it.amyProject == UUID.fromString(project) }).isTrue()

    }


    private fun store(project: String, column: String, warning: Int, overdue: Int, critical: Int) {

        this.ageThresholdRepo.insert(
            AgeThresholdEntity.newInstance(
                amyProject = UUID.fromString(project),
                columnName = column,
                criticalDays = critical,
                overdueDays = overdue,
                warningDays = warning
            )
        )

    }


    private fun createProject(name: String): String {

        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val body = """{"name":"Thresholds $name $suffix","jiraFilterId":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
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

        const val PASSWORD = "an-age-threshold-password-123"

    }


}

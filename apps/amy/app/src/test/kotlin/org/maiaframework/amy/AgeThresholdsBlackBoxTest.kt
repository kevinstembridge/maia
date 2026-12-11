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


    @Test
    fun `a project admin saves a matrix and a system admin may too, and a later read returns it`() {

        val project = createProject("save")
        val admin = signedIn(user("admin-save", "AMY_PROJECT_ADMIN", project))

        val saved = put(project, admin, matrix("To Do" to listOf(1, 2, 3), "Doing" to listOf(5, 10, 15)))

        assertThat(saved).hasStatusOk()
        assertThat(storedFor(project)).containsOnlyKeys("To Do", "Doing")
        // A saved row wins over the defaults even when equal to them
        assertThat(storedFor(project)["Doing"]).isEqualTo(Triple(5, 10, 15))
        val tree = mapper.readTree(send("GET", "/api/amy/projects/$project/age-thresholds", admin).response.contentAsString)
        assertThat(tree.path("thresholds").size()).isEqualTo(2)
        // The wire shape is flat: the days sit beside the column name
        assertThat(tree.path("thresholds").get(0).path("warningDays").isInt).isTrue()
        assertThat(tree.path("defaults").path("criticalDays").asInt()).isEqualTo(15)
        assertThat(put(project, signedIn(ADMIN_EMAIL, ADMIN_PASSWORD), matrix("To Do" to listOf(4, 5, 6)))).hasStatusOk()
        assertThat(storedFor(project)).containsOnlyKeys("To Do")
        // The largest accepted value is 3650 days
        assertThat(put(project, admin, matrix("To Do" to listOf(1, 2, 3650)))).hasStatusOk()
        assertThat(storedFor(project)["To Do"]).isEqualTo(Triple(1, 2, 3650))

    }


    @Test
    fun `saving replaces the whole set, so rows for columns no longer in the body are dropped, and other projects are untouched`() {

        val project = createProject("replace")
        val other = createProject("replace-other")
        store(project, "In Review", 2, 4, 6)
        store(project, "Long Gone Column", 7, 8, 9)
        store(other, "Long Gone Column", 20, 30, 40)
        val admin = signedIn(user("admin-replace", "AMY_PROJECT_ADMIN", project))

        assertThat(put(project, admin, matrix("In Review" to listOf(3, 6, 9), "Doing" to listOf(1, 2, 3)))).hasStatusOk()

        assertThat(storedFor(project)).containsOnlyKeys("In Review", "Doing")
        assertThat(storedFor(project)["In Review"]).isEqualTo(Triple(3, 6, 9))
        assertThat(storedFor(other)["Long Gone Column"]).isEqualTo(Triple(20, 30, 40))

    }


    @Test
    fun `a viewer, a user with no access and an anonymous caller cannot save and nothing is stored`() {

        val project = createProject("refuse")
        store(project, "In Review", 2, 4, 6)
        val viewer = signedIn(user("viewer-refuse", "AMY_PROJECT_VIEW", project))
        val outsider = signedIn(user("outsider-refuse", null, null))

        assertThat(put(project, viewer, matrix("In Review" to listOf(7, 8, 9))).response.status).isEqualTo(403)
        assertThat(put(project, outsider, matrix("In Review" to listOf(7, 8, 9))).response.status).isEqualTo(404)
        assertThat(mockMvc.put().uri("/api/amy/projects/$project/age-thresholds").contentType("application/json")
            .content(matrix("In Review" to listOf(7, 8, 9))).exchange().response.status).isIn(401, 403)

        assertThat(storedFor(project)).isEqualTo(mapOf("In Review" to Triple(2, 4, 6)))

    }


    @Test
    fun `invalid matrices are refused with a clear error and nothing is stored`() {

        val project = createProject("invalid")
        store(project, "In Review", 2, 4, 6)
        val admin = signedIn(user("admin-invalid", "AMY_PROJECT_ADMIN", project))
        val ok = """{"columnName":"Doing","warningDays":1,"overdueDays":2,"criticalDays":3}"""

        fun row(w: String, o: String, c: String) = """{"columnName":"Bad","warningDays":$w,"overdueDays":$o,"criticalDays":$c}"""

        val bodies = mapOf(
            "not a whole number" to row("1.5", "2", "3"),
            "text" to row("\"abc\"", "2", "3"),
            "zero" to row("0", "2", "3"),
            "negative" to row("-1", "2", "3"),
            "blank (null)" to row("null", "2", "3"),
            "blank (empty text)" to row("\"\"", "2", "3"),
            "missing value" to """{"columnName":"Bad","warningDays":1,"overdueDays":2}""",
            "equal warning and overdue" to row("3", "3", "4"),
            "decreasing" to row("5", "4", "6"),
            "overdue equals critical" to row("1", "5", "5"),
            "above the maximum" to row("1", "2", "3651"),
            "beyond Int" to row("1", "2", "99999999999"),
            "blank column name" to """{"columnName":" ","warningDays":1,"overdueDays":2,"criticalDays":3}""",
        )
        for ((why, bad) in bodies) {
            val result = put(project, admin, """{"thresholds":[$ok,$bad]}""")
            assertThat(result.response.status).describedAs(why).isEqualTo(400)
            assertThat(mapper.readTree(result.response.contentAsString).path("detail").asString()).describedAs(why).isNotBlank()
        }

        for (tooBig in listOf("3651", "99999999999")) {
            val detail = mapper.readTree(put(project, admin, """{"thresholds":[${row("1", "2", tooBig)}]}""").response.contentAsString).path("detail").asString()
            assertThat(detail).describedAs(tooBig).contains("from 1 to 3650")
        }

        val duplicate = put(project, admin, """{"thresholds":[$ok,$ok]}""")
        assertThat(duplicate.response.status).isEqualTo(400)
        assertThat(storedFor(project)).isEqualTo(mapOf("In Review" to Triple(2, 4, 6)))

    }


    @Test
    fun `saving never calls Jira`() {

        val project = createProject("nojira")
        val admin = signedIn(user("admin-nojira", "AMY_PROJECT_ADMIN", project))
        val before = fakeJira.requests.size

        assertThat(put(project, admin, matrix("To Do" to listOf(1, 2, 3)))).hasStatusOk()

        assertThat(fakeJira.requests.size).isEqualTo(before)

    }


    private fun matrix(vararg rows: Pair<String, List<Int>>): String =
        """{"thresholds":[${rows.joinToString(",") { (c, v) -> """{"columnName":"$c","warningDays":${v[0]},"overdueDays":${v[1]},"criticalDays":${v[2]}}""" }}]}"""


    private fun put(project: String, session: MockHttpSession, body: String) = send("PUT", "/api/amy/projects/$project/age-thresholds", session, body)


    private fun storedFor(project: String): Map<String, Triple<Int, Int, Int>> =
        this.ageThresholdRepo.findAllAsSequence().filter { it.amyProject == UUID.fromString(project) }
            .associate { it.columnName to Triple(it.warningDays, it.overdueDays, it.criticalDays) }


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
        val body = """{"name":"Thresholds $name $suffix","jiraFilterId":null,"boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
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

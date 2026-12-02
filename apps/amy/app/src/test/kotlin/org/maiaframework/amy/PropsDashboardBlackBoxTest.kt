package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeJiraServer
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


/**
 * The operations endpoints for properties: who may read and who may change an override, and that secrets stay masked
 * everywhere they could leak.
 */
class PropsDashboardBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private val mapper = JsonMapper.builder().build()

    private val suffix = UUID.randomUUID().toString().take(8)

    private lateinit var seededAdmin: MockHttpSession

    private lateinit var readOnly: MockHttpSession

    private lateinit var togglesOnly: MockHttpSession

    private lateinit var projectAdmin: MockHttpSession

    private lateinit var viewer: MockHttpSession

    private lateinit var noGroup: MockHttpSession


    @BeforeAll
    fun setUp() {

        seededAdmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        readOnly = signedIn(user("read-only", ownAuthorities = listOf("MAIA_PROPS_READ")), PASSWORD)
        togglesOnly = signedIn(user("toggles-only", ownAuthorities = listOf("MAIA_TOGGLES_READ", "MAIA_TOGGLES_WRITE")), PASSWORD)
        projectAdmin = signedIn(memberOf("project-admin", "AMY_PROJECT_ADMIN"), PASSWORD)
        viewer = signedIn(memberOf("viewer", "AMY_PROJECT_VIEW"), PASSWORD)
        noGroup = signedIn(user("no-group"), PASSWORD)

    }


    @Test
    fun `the endpoints by user`() {

        val name = "amy.test.endpoints.$suffix"
        data class Expected(val who: String, val session: MockHttpSession, val read: Int, val write: Int)

        listOf(
            Expected("seeded admin", seededAdmin, 200, 200),
            Expected("read only", readOnly, 200, 403),
            Expected("toggles only", togglesOnly, 403, 403),
            Expected("project admin", projectAdmin, 403, 403),
            Expected("viewer", viewer, 403, 403),
            Expected("no group", noGroup, 403, 403),
        ).forEach { e ->
            assertThat(send("GET", "/api/ops/props", e.session).response.status).describedAs("${e.who}: list").isEqualTo(e.read)
            assertThat(send("GET", "/api/ops/props/$name/history", e.session).response.status).describedAs("${e.who}: history").isEqualTo(e.read)
            val set = send("POST", "/api/ops/props/$name", e.session, """{"propertyValue":"v-${e.who}","comment":null,"reviewDate":null}""")
            assertThat(set.response.status).describedAs("${e.who}: set").isEqualTo(e.write)
            val remove = send("DELETE", "/api/ops/props/$name", e.session)
            assertThat(remove.response.status).describedAs("${e.who}: remove").isEqualTo(if (e.write == 200) 204 else e.write)
        }

        val anonymous = MockHttpSession()
        assertThat(send("GET", "/api/ops/props", anonymous).response.status).isIn(401, 403)
        assertThat(send("GET", "/api/ops/props/$name/history", anonymous).response.status).isIn(401, 403)
        assertThat(send("POST", "/api/ops/props/$name", anonymous, """{"propertyValue":"x","comment":null,"reviewDate":null}""").response.status).isIn(401, 403)
        assertThat(send("DELETE", "/api/ops/props/$name", anonymous).response.status).isIn(401, 403)

    }


    @Test
    fun `an unknown path under the operations prefix is closed to a user holding no Maia authority`() {

        assertThat(send("GET", "/api/ops/nothing-here", projectAdmin).response.status).isEqualTo(403)
        assertThat(send("GET", "/api/ops/nothing-here", MockHttpSession()).response.status).isIn(401, 403)

    }


    @Test
    fun `an override is set, shown and removed and the history records each change`() {

        val name = "amy.test.override.$suffix"

        assertThat(send("POST", "/api/ops/props/$name", seededAdmin, """{"propertyValue":"first","comment":"why","reviewDate":null}""")).hasStatusOk()
        assertThat(property(name)["effectiveValue"].asString()).isEqualTo("first")
        assertThat(property(name)["isOverridden"].asBoolean()).isTrue()

        assertThat(send("DELETE", "/api/ops/props/$name", seededAdmin, null)).hasStatus(204)
        assertThat(allProperties().none { it["propertyName"].asString() == name }).isTrue()

        val history = mapper.readTree(send("GET", "/api/ops/props/$name/history", readOnly).response.contentAsString)
        assertThat(history.size()).isEqualTo(2)

    }


    @Test
    fun `the Jira token, the SendGrid key and the database password are masked in every value and in the history`() {

        val secrets = mapOf(
            "amy.jira.token" to FakeJiraServer.DEFAULT_TOKEN,
            "amy.mail.sendgrid-api-key" to "sg-super-secret-$suffix",
            "spring.datasource.password" to "db-super-secret-$suffix",
        )

        try {
            // The ones the test environment does not itself configure get an override, which is a secret value too
            secrets.filterKeys { it != "amy.jira.token" }.forEach { (name, value) ->
                assertThat(send("POST", "/api/ops/props/$name", seededAdmin, """{"propertyValue":"$value","comment":null,"reviewDate":null}""")).hasStatusOk()
            }

            val body = send("GET", "/api/ops/props", seededAdmin).response.contentAsString
            secrets.forEach { (name, value) ->
                assertThat(body).describedAs("the list must not contain the value of $name").doesNotContain(value)
                val p = property(name)
                assertThat(p["effectiveValue"].asString()).isEqualTo("******")
                assertThat(p["environmentValue"].asString()).isEqualTo("******")
                val history = send("GET", "/api/ops/props/$name/history", seededAdmin).response.contentAsString
                assertThat(history).doesNotContain(value)
            }
            assertThat(mapper.readTree(send("GET", "/api/ops/props/amy.mail.sendgrid-api-key/history", seededAdmin).response.contentAsString)[0]["propertyValue"].asString())
                .isEqualTo("******")
        } finally {
            secrets.keys.filter { it != "amy.jira.token" }.forEach { send("DELETE", "/api/ops/props/$it", seededAdmin) }
        }

    }


    @Test
    fun `every property whose name looks secret is masked, and every known amy secret has such a name`() {

        val fragments = listOf("password", "secret", "key", "token", "credential")
        val looksSecret = { name: String -> fragments.any { name.contains(it, ignoreCase = true) } }

        val properties = allProperties().toList()
        assertThat(properties).isNotEmpty()

        properties.filter { looksSecret(it["propertyName"].asString()) }.forEach {
            val name = it["propertyName"].asString()
            assertThat(it["isSensitive"].asBoolean()).describedAs("$name is flagged sensitive").isTrue()
            listOf("effectiveValue", "environmentValue").forEach { field ->
                assertThat(it[field].isNull || it[field].asString() == "******")
                    .describedAs("$name $field is masked or absent, was ${it[field]}").isTrue()
            }
        }

        // If amy ever takes a secret under a name without a masked fragment, this fails and the name must change
        listOf(
            "amy.jira.token", "amy.mail.sendgrid-api-key", "spring.datasource.password", "spring.flyway.password", "amy.admin.password"
        ).forEach { assertThat(looksSecret(it)).describedAs("$it must contain a masked fragment").isTrue() }

    }


    private fun allProperties(): JsonNode = mapper.readTree(send("GET", "/api/ops/props", seededAdmin).response.contentAsString)


    private fun property(name: String): JsonNode = allProperties().first { it["propertyName"].asString() == name }


    /** Creates an active user and returns the address. */
    private fun user(name: String, ownAuthorities: List<String> = emptyList()): String {

        val email = "$name-$suffix@amy.test"
        this.userRepo.insert(
            UserEntity.newInstance(
                authorities = ownAuthorities.map { Authority(it) },
                emailAddress = EmailAddress(email),
                inviteExpiresTimestamp = null,
                encryptedPassword = this.passwordEncoder.encode(PASSWORD),
                name = name,
                state = UserState.ACTIVE
            )
        )
        return email

    }


    private fun memberOf(name: String, groupAuthority: String): String {

        val email = user(name)
        val group = UserGroupEntity.newInstance(authorities = listOf(Authority(groupAuthority)), description = name, name = "$name $suffix")
        this.userGroupRepo.insert(group)
        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = this.userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id))
        return email

    }



    companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}

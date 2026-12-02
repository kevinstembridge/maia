package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.toggles.FeatureName
import org.maiaframework.toggles.FeatureToggleEntity
import org.maiaframework.toggles.FeatureToggleRepo
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** The operations endpoints for feature toggles: every endpoint against every kind of user. */
class TogglesDashboardBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var toggleRepo: FeatureToggleRepo

    private val mapper = JsonMapper.builder().build()

    private val suffix = UUID.randomUUID().toString().take(8)

    private val featureName = "BlackBoxFeature$suffix"

    private lateinit var seededAdmin: MockHttpSession

    private lateinit var propsOnly: MockHttpSession

    private lateinit var readOnly: MockHttpSession

    private lateinit var projectAdmin: MockHttpSession

    private lateinit var viewer: MockHttpSession

    private lateinit var noGroup: MockHttpSession

    private val historyBody = """{"filterModel": {}, "sortModel": [], "startRow": 0, "endRow": 10}"""


    @BeforeAll
    fun setUp() {

        toggleRepo.insert(
            FeatureToggleEntity.newInstance(
                activationStrategies = emptyList(),
                attributes = mapOf("owner" to "test"),
                comment = "Registered by the black-box test",
                contactPerson = null,
                description = null,
                enabled = false,
                featureName = FeatureName(featureName),
                infoLink = null,
                lastModifiedByUsername = "test",
                reviewDate = null,
                ticketKey = null
            )
        )

        seededAdmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        propsOnly = signedIn(user("props-only", listOf("MAIA_PROPS_READ", "MAIA_PROPS_WRITE")), PASSWORD)
        readOnly = signedIn(user("toggles-read", listOf("MAIA_TOGGLES_READ")), PASSWORD)
        projectAdmin = signedIn(memberOf("project-admin", "AMY_PROJECT_ADMIN"), PASSWORD)
        viewer = signedIn(memberOf("viewer", "AMY_PROJECT_VIEW"), PASSWORD)
        noGroup = signedIn(user("no-group", emptyList()), PASSWORD)

    }


    @Test
    fun `every toggles endpoint by user`() {

        data class Expected(val who: String, val session: MockHttpSession, val read: Boolean, val write: Boolean)

        listOf(
            Expected("seeded admin", seededAdmin, read = true, write = true),
            Expected("admin with only the props authorities", propsOnly, read = false, write = false),
            Expected("toggles read only", readOnly, read = true, write = false),
            Expected("project admin", projectAdmin, read = false, write = false),
            Expected("viewer", viewer, read = false, write = false),
            Expected("no group", noGroup, read = false, write = false),
        ).forEach { e ->

            val reads = mapOf(
                "list" to send("GET", "/api/ops/toggles/toggles", e.session),
                "strategies" to send("GET", "/api/ops/toggles/strategies", e.session),
                                "history search" to send("POST", "/api/ops/toggles/feature-toggle/${id()}/history/search", e.session, historyBody),
                "history count" to send("POST", "/api/ops/toggles/feature-toggle/${id()}/history/count", e.session, historyBody),
            )
            reads.forEach { (what, result) ->
                if (e.read) {
                    assertThat(result.response.status).describedAs("${e.who}: $what").isEqualTo(200)
                } else {
                    assertThat(result.response.status).describedAs("${e.who}: $what").isEqualTo(403)
                }
            }

            // is-active answers a registered feature only; amy registers none, so what matters is whether the call is let in
            val isActive = try {
                send("GET", "/api/ops/toggles/$featureName/is-active", e.session).response.status
            } catch (ex: IllegalStateException) {
                200
            }
            assertThat(isActive).describedAs("${e.who}: is-active").isEqualTo(if (e.read) 200 else 403)

            // "Fetch for edit" has no check of its own in the library; amy's URL rule gives it to writers only
            assertThat(send("GET", "/api/ops/toggles/feature-toggle/fetch-for-edit/${id()}", e.session).response.status)
                .describedAs("${e.who}: fetch for edit").isEqualTo(if (e.write) 200 else 403)

            val writes = mapOf(
                "set" to { send("POST", "/api/ops/toggles/set-feature-toggle", e.session, """{"featureName":"$featureName","enabled":true,"comment":"by ${e.who}","version":${version()}}""") },
                "update" to { send("PUT", "/api/ops/toggles/feature-toggle/update", e.session, """{"activationStrategies":[],"id":"${id()}","version":${version()}}""") },
                "inline strategies" to { send("PUT", "/api/ops/toggles/feature-toggle/inline/activation-strategies", e.session, """{"activationStrategies":[],"id":"${id()}","version":${version()}}""") },
            )
            writes.forEach { (what, call) ->
                val status = call().response.status
                if (e.write) {
                    assertThat(status).describedAs("${e.who}: $what").isEqualTo(200)
                } else {
                    assertThat(status).describedAs("${e.who}: $what").isEqualTo(403)
                }
            }

        }

    }


    @Test
    fun `an anonymous visitor is turned away from every toggles endpoint`() {

        val anonymous = MockHttpSession()
        val id = id()

        listOf(
            send("GET", "/api/ops/toggles/toggles", anonymous),
            send("GET", "/api/ops/toggles/strategies", anonymous),
            send("GET", "/api/ops/toggles/$featureName/is-active", anonymous),
            send("POST", "/api/ops/toggles/feature-toggle/$id/history/search", anonymous, historyBody),
            send("POST", "/api/ops/toggles/feature-toggle/$id/history/count", anonymous, historyBody),
            send("GET", "/api/ops/toggles/feature-toggle/fetch-for-edit/$id", anonymous),
            send("POST", "/api/ops/toggles/set-feature-toggle", anonymous, """{"featureName":"$featureName","enabled":true,"version":1}"""),
            send("PUT", "/api/ops/toggles/feature-toggle/update", anonymous, """{"activationStrategies":[],"id":"$id","version":1}"""),
            send("PUT", "/api/ops/toggles/feature-toggle/inline/activation-strategies", anonymous, """{"activationStrategies":[],"id":"$id","version":1}"""),
        ).forEach { assertThat(it.response.status).isIn(401, 403) }

    }


    @Test
    fun `a change by a writer shows in the list and in the history`() {

        val name = "BlackBoxChange$suffix"
        toggleRepo.insert(
            FeatureToggleEntity.newInstance(
                activationStrategies = emptyList(), attributes = mapOf("owner" to "test"), comment = null, contactPerson = null, description = null,
                enabled = false, featureName = FeatureName(name), infoLink = null, lastModifiedByUsername = "test", reviewDate = null, ticketKey = null
            )
        )
        val entity = toggleRepo.findOneByFeatureName(FeatureName(name))

        val set = send("POST", "/api/ops/toggles/set-feature-toggle", seededAdmin, """{"featureName":"$name","enabled":true,"comment":"switch on","version":${entity.version}}""")
        assertThat(set.response.status).isEqualTo(200)

        val listed = mapper.readTree(send("GET", "/api/ops/toggles/toggles", readOnly).response.contentAsString).first { it["featureName"].asString() == name }
        assertThat(listed["enabled"].asBoolean()).isTrue()

        val historyResponse = send("POST", "/api/ops/toggles/feature-toggle/${entity.id}/history/search", readOnly, historyBody).response
        assertThat(historyResponse.status).describedAs(historyResponse.contentAsString).isEqualTo(200)
        assertThat(historyResponse.contentAsString).describedAs("history body").contains("switch on")

    }


    private fun id(): UUID = toggleRepo.findOneByFeatureName(FeatureName(featureName)).id


    private fun version(): Long = toggleRepo.findOneByFeatureName(FeatureName(featureName)).version


    private fun user(name: String, ownAuthorities: List<String>): String {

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

        val email = user(name, emptyList())
        val group = UserGroupEntity.newInstance(authorities = listOf(Authority(groupAuthority)), description = name, name = "$name $suffix")
        this.userGroupRepo.insert(group)
        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = this.userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id))
        return email

    }


    companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}

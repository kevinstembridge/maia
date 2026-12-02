package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.assertj.MvcTestResult
import org.springframework.jdbc.core.JdbcTemplate


class AllowlistBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    @BeforeAll
    fun createOrdinaryUser() {

        if (this.userRepo.findOneOrNullByEmailAddress(EmailAddress(ORDINARY_EMAIL)) == null) {
            this.userRepo.insert(
                UserEntity.newInstance(
                    authorities = listOf(Authority("AMY_PROJECT_VIEW")),
                    emailAddress = EmailAddress(ORDINARY_EMAIL),
                    encryptedPassword = this.passwordEncoder.encode(ORDINARY_PASSWORD),
                    name = "Ordinary User",
                    state = UserState.ACTIVE
                )
            )
        }

    }


    @Test
    fun `a system admin can add, edit and remove an allowlist entry and each change is recorded in history`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val created = send("POST", "/api/jira-project-allowlist-entry/create", session, """{"jiraProjectKey":"HIST"}""")
        assertThat(created).hasStatus(201)
        val id = created.response.contentAsString.substringAfter("\"id\":\"").substringBefore("\"")

        val grid = send("POST", "/api/jira-project-allowlist-entry-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0,"endRow":100}""")
        assertThat(grid).hasStatusOk()
        assertThat(grid.response.contentAsString).contains("HIST")

        val fetched = send("GET", "/api/jira-project-allowlist-entry/fetch-for-edit/$id", session)
        val version = fetched.response.contentAsString.substringAfter("\"version\":").takeWhile { it.isDigit() }

        val updated = send(
            "PUT", "/api/jira-project-allowlist-entry/update", session,
            """{"id":"$id","jiraProjectKey":"HIST2","version":$version}"""
        )
        assertThat(updated).hasStatusOk()

        assertThat(send("DELETE", "/api/jira-project-allowlist-entry/$id", session)).hasStatusOk()

        val changeTypes = this.jdbcTemplate.queryForList(
            "select change_type from amy.jira_project_allowlist_entry_history where id = ?::uuid order by version",
            String::class.java, id
        )
        assertThat(changeTypes).containsExactly("CREATE", "UPDATE", "DELETE")

    }


    @Test
    fun `a duplicate Jira project key is rejected with a clear message`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(send("POST", "/api/jira-project-allowlist-entry/create", session, """{"jiraProjectKey":"DUP"}""")).hasStatus(201)

        val exists = send("POST", "/api/jira_project_allowlist_entry/exists_by_jira_project_key", session, """{"jiraProjectKey":"DUP"}""")
        assertThat(exists).hasStatusOk()
        assertThat(exists.response.contentAsString).contains("already in use")

        val again = send("POST", "/api/jira-project-allowlist-entry/create", session, """{"jiraProjectKey":"DUP"}""")
        assertThat(again.response.status).isBetween(400, 409)
        assertThat(again.response.contentAsString).contains("DUP").containsIgnoringCase("already")

    }


    @Test
    fun `a user without the system admin authority is refused by every admin endpoint`() {

        val session = signedIn(ORDINARY_EMAIL, ORDINARY_PASSWORD)

        val refused = listOf(
            send("POST", "/api/jira-project-allowlist-entry/create", session, """{"jiraProjectKey":"NOPE"}"""),
            send("POST", "/api/jira-project-allowlist-entry-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}"""),
            send("POST", "/api/user-group/create", session, """{"name":"g","authorities":[]}"""),
            send("POST", "/api/user-group-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}"""),
            send("POST", "/api/user-group-membership-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}"""),
            send("POST", "/api/group-project-link-blotter/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}"""),
            send("POST", "/api/user/${java.util.UUID.randomUUID()}/history/search", session, """{"filterModel":{},"sortModel":[],"startRow":0}"""),
            send("GET", "/api/jira-project-allowlist-entry/fetch-for-edit/${java.util.UUID.randomUUID()}", session),
        )

        refused.forEach { assertThat(it).hasStatus(403) }

    }


    @Test
    fun `an anonymous visitor is refused the admin endpoints`() {

        val result = send("POST", "/api/jira-project-allowlist-entry-blotter/search", MockHttpSession(), """{"filterModel":{},"sortModel":[],"startRow":0}""")

        assertThat(result.response.status).isIn(401, 403)

    }


    @Test
    fun `the current user of an ordinary user does not hold the system admin authority`() {

        val session = signedIn(ORDINARY_EMAIL, ORDINARY_PASSWORD)

        val current = mockMvc.get().uri("/api/current_user").session(session).exchange()

        assertThat(current.response.contentAsString).doesNotContain("AMY_SYSADMIN").contains("AMY_PROJECT_VIEW")

    }


    private fun signedIn(email: String, password: String): MockHttpSession {

        val session = MockHttpSession()
        assertThat(login(email, password, session)).hasStatusOk()
        return session

    }


    private fun send(method: String, uri: String, session: MockHttpSession, body: String? = null): MvcTestResult {

        val csrf = `fetch CSRF cookie`()

        val request = when (method) {
            "POST" -> mockMvc.post()
            "PUT" -> mockMvc.put()
            "DELETE" -> mockMvc.delete()
            else -> mockMvc.get()
        }.uri(uri)
            .session(session)
            .header("X-XSRF-TOKEN", csrf.value)
            .cookie(csrf)

        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body)
        }

        return request.exchange()

    }


    companion object {

        const val ORDINARY_EMAIL = "ordinary@amy.test"
        const val ORDINARY_PASSWORD = "an-ordinary-password-123"

    }


}

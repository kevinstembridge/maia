package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.config.JiraHealthIndicator
import org.maiaframework.amy.jira.fake.FakeJiraServer
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession


@org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension::class)
class JiraHealthBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var jiraHealth: JiraHealthIndicator


    private val identity = "/rest/api/3/myself"


    @BeforeEach
    fun resetSharedState() {

        fakeJira.clearScripts()
        fakeJira.requests.clear()
        jiraHealth.clearCache()

    }


    private fun probe(path: String = "/actuator/health", session: MockHttpSession? = null): Pair<Int, String> {

        val result = if (session == null) mockMvc.get().uri(path).exchange() else send("GET", path, session)
        return result.response.status to result.response.contentAsString

    }


    private fun admin() = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)


    private fun assertNoSecrets(body: String) {

        assertThat(body)
            .doesNotContain(FakeJiraServer.DEFAULT_TOKEN)
            .doesNotContain(FakeJiraServer.DEFAULT_EMAIL)
            .doesNotContain(RESPONSE_BODY_MARKER)

    }


    @Test
    fun `jira answering is UP for everyone`() {

        val (anonStatus, anonBody) = probe()
        assertThat(anonStatus).isEqualTo(200)
        assertThat(anonBody).contains("\"status\":\"UP\"").doesNotContain("components")

        jiraHealth.clearCache()
        val (adminStatus, adminBody) = probe(session = admin())
        assertThat(adminStatus).isEqualTo(200)
        assertThat(adminBody).contains("\"jira\":{\"status\":\"UP\"")
        assertNoSecrets(anonBody + adminBody)

    }


    @Test
    fun `jira rejecting the credentials is DOWN with that reason for a system admin only`() {

        fakeJira.script(identity, ScriptedResponse(401, body = RESPONSE_BODY_MARKER))
        val (status, anonBody) = probe()
        assertThat(status).isEqualTo(503)
        assertThat(anonBody).contains("\"status\":\"DOWN\"").doesNotContain("components").doesNotContain("credentials")

        jiraHealth.clearCache()
        fakeJira.script(identity, ScriptedResponse(403, body = RESPONSE_BODY_MARKER))
        val (adminStatus, adminBody) = probe(session = admin())
        assertThat(adminStatus).isEqualTo(503)
        assertThat(adminBody).contains("\"jira\":{\"details\":{\"reason\":\"credentials rejected\"},\"status\":\"DOWN\"}")
        assertNoSecrets(anonBody + adminBody)

    }


    @Test
    fun `jira erroring, throttling, hanging or dropping the connection is DOWN as unreachable or erroring`() {

        listOf(
            ScriptedResponse(500, body = RESPONSE_BODY_MARKER),
            ScriptedResponse(429, body = RESPONSE_BODY_MARKER),
            ScriptedResponse(200, hangMillis = 10_000),
            ScriptedResponse(200, dropConnection = true),
        ).forEach { scripted ->

            jiraHealth.clearCache()
            fakeJira.script(identity, scripted)
            val (anonStatus, anonBody) = probe()
            assertThat(anonStatus).isEqualTo(503)
            assertThat(anonBody).contains("\"status\":\"DOWN\"").doesNotContain("components")

            jiraHealth.clearCache()
            fakeJira.script(identity, scripted)
            val (adminStatus, adminBody) = probe(session = admin())
            assertThat(adminStatus).isEqualTo(503)
            assertThat(adminBody).contains("unreachable or erroring").doesNotContain("credentials rejected")
            assertNoSecrets(anonBody + adminBody)

        }

    }


    @Test
    fun `a failed probe is logged at warn with the exception class and HTTP status and nothing Jira said`(output: org.springframework.boot.test.system.CapturedOutput) {

        fakeJira.script(identity, ScriptedResponse(500, body = RESPONSE_BODY_MARKER))
        probe()

        val line = output.all.lines().single { it.contains("Jira health check failed") }
        assertThat(line).contains("WARN").contains("JiraRequestException").contains("HTTP status 500")
        assertThat(line).doesNotContain(RESPONSE_BODY_MARKER).doesNotContain(FakeJiraServer.DEFAULT_TOKEN)
            .doesNotContain(FakeJiraServer.DEFAULT_EMAIL).doesNotContain(fakeJira.baseUrl)

        jiraHealth.clearCache()
        fakeJira.script(identity, ScriptedResponse(401, body = RESPONSE_BODY_MARKER))
        probe()

        assertThat(output.all.lines().filter { it.contains("Jira health check failed") }.last())
            .contains("JiraCredentialException").contains("HTTP status 401").doesNotContain(FakeJiraServer.DEFAULT_EMAIL)

    }


    @Test
    fun `a second probe inside the cache time makes no call to jira, and one call is made without retries`() {

        fakeJira.script(identity, ScriptedResponse(500))

        probe()
        probe()
        probe(session = admin())

        assertThat(fakeJira.requestsTo(identity)).hasSize(1)

    }


    @Test
    fun `liveness and readiness stay UP while jira is down and the overall health is DOWN`() {

        fakeJira.script(identity, ScriptedResponse(500))

        assertThat(probe().first).isEqualTo(503)
        assertThat(probe("/actuator/health/liveness")).satisfies({ assertThat(it.first).isEqualTo(200); assertThat(it.second).contains("UP") })
        assertThat(probe("/actuator/health/readiness")).satisfies({ assertThat(it.first).isEqualTo(200); assertThat(it.second).contains("UP") })
        assertThat(fakeJira.requestsTo(identity)).hasSize(1)

    }


    @Test
    fun `the fake jira checks credentials on the identity call`() {

        // Wrong credentials are what a revoked token looks like: no script, the fake itself answers 401.
        val client = java.net.http.HttpClient.newHttpClient()
        val response = client.send(
            java.net.http.HttpRequest.newBuilder(java.net.URI.create(fakeJira.baseUrl + identity)).GET().build(),
            java.net.http.HttpResponse.BodyHandlers.ofString()
        )
        assertThat(response.statusCode()).isEqualTo(401)

    }


    private companion object {

        const val RESPONSE_BODY_MARKER = "JIRA-RESPONSE-BODY-MARKER"

    }


}

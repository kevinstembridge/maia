package org.maiaframework.amy.jira

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.maiaframework.amy.jira.fake.FakeJiraServer
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.maiaframework.http.HttpClientFacade
import org.maiaframework.json.JsonFacade
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import tools.jackson.databind.json.JsonMapper
import java.time.Duration
import java.util.Base64


/** The Jira client against a fake Jira over real HTTP: no live Jira and no token. */
@ExtendWith(OutputCaptureExtension::class)
class JiraClientTest {


    private val servers = mutableListOf<FakeJiraServer>()


    @AfterEach
    fun stopServers() {
        servers.forEach { it.close() }
    }


    private fun fake(site: org.maiaframework.amy.jira.fake.FakeJiraSite) = FakeJiraServer(site).also { servers.add(it) }


    private fun client(
        server: FakeJiraServer,
        sleeps: MutableList<Duration> = mutableListOf(),
        token: String = FakeJiraServer.DEFAULT_TOKEN,
        maxRetries: Int = 4,
        pageSize: Int = 10
    ): JiraClient {

        val properties = JiraProperties(
            baseUrl = server.baseUrl,
            email = FakeJiraServer.DEFAULT_EMAIL,
            token = token,
            pageSize = pageSize,
            maxRetries = maxRetries,
            retryBaseDelay = Duration.ofMillis(10),
            retryMaxDelay = Duration.ofSeconds(60)
        )

        return JiraClient(HttpClientFacade(JsonFacade(JsonMapper.builder().build())), JsonFacade(JsonMapper.builder().build()), properties) { sleeps.add(it) }

    }


    @Test
    fun `an unknown filter is not found unless the fake is told to answer any filter id`() {

        val server = fake(FakeJiraSites.la())

        assertThatThrownBy { client(server).filter("10067") }.isInstanceOf(JiraRequestException::class.java)

        server.unknownFilterJql = "project = LA"
        val filter = client(server).filter("10067")

        assertThat(filter.id).isEqualTo("10067")
        assertThat(filter.jql).isEqualTo("project = LA")
        // a filter the site does define is still answered as itself
        assertThat(client(server).filter("10001").jql).contains("issuetype = Bug")

    }


    @Test
    fun `search returns every issue of a multi page result`() {

        val server = fake(FakeJiraSites.la())

        val issues = client(server).searchIssues("project = LA")

        assertThat(issues).hasSize(77)
        assertThat(issues.map { it.key }).doesNotHaveDuplicates()
        assertThat(server.requestsTo("/rest/api/3/search/jql")).hasSizeGreaterThanOrEqualTo(8)
        assertThat(issues.first().created).isNotNull()

    }


    @Test
    fun `status history is complete even when the issue has a long changelog`() {

        val server = fake(FakeJiraSites.edgeCases())
        val client = client(server)
        val issues = client.searchIssues("project = EDG").associateBy { it.key }

        val history = client.statusHistory(issues.values.map { it.id })

        // EDG-5 has 60 later edits to another field; the expand=changelog cap would have dropped its early transitions
        val capped = history.getValue(issues.getValue("EDG-5").id)
        assertThat(capped.map { it.toStatusId }).containsExactly("20002", "20003")
        assertThat(capped.map { it.fromStatusId }).containsExactly("20001", "20002")

        // Reopened: In Progress, Done, then In Progress again
        val reopened = history.getValue(issues.getValue("EDG-1").id)
        assertThat(reopened.map { it.toStatusId }).containsExactly("20002", "20005", "20002")
        assertThat(reopened.map { it.at }).isSorted()

        // Skips in progress: straight to Done
        assertThat(history.getValue(issues.getValue("EDG-2").id).map { it.toStatusId }).containsExactly("20005")

    }


    @Test
    fun `board configuration has the columns in board order with their statuses`() {

        val configuration = client(fake(FakeJiraSites.la())).boardConfiguration(1)

        assertThat(configuration.name).isEqualTo("LA board")
        assertThat(configuration.columns.map { it.name }).containsExactly(
            "Backlog", "Triage", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup", "Done"
        )
        assertThat(configuration.columns.first().statusIds).isEmpty()
        assertThat(configuration.columns[1].statusIds).containsExactly("10013", "10000")

    }


    @Test
    fun `board issues are those the board returns, not every issue of the project`() {

        val laIssues = client(fake(FakeJiraSites.la())).boardIssues(1)
        assertThat(laIssues).hasSize(64)
        assertThat(laIssues.map { it.issueType }).doesNotContain("Epic")

        val edgeIssues = client(fake(FakeJiraSites.edgeCases())).boardIssues(2)
        // the epic is filtered out and the Parked issue's status is mapped to no column
        assertThat(edgeIssues.map { it.key }).containsExactlyInAnyOrder("EDG-1", "EDG-2", "EDG-3", "EDG-5", "EDG-7", "EDG-8", "EDG-9")

    }


    @Test
    fun `board issues fall back to the agile endpoint when the software one is missing`() {

        val server = fake(FakeJiraSites.la())
        server.softwareBoardIssueEndpointEnabled = false

        val issues = client(server, pageSize = 20).boardIssues(1)

        assertThat(issues).hasSize(64)
        assertThat(server.requestsTo("/rest/agile/1.0/board/1/issue")).hasSizeGreaterThanOrEqualTo(4)

    }


    @Test
    fun `boards are listed without duplicates`() {

        val client = client(fake(FakeJiraSites.la()))

        assertThat(client.boards().map { it.name }).containsExactly("LA board")

    }


    @Test
    fun `a throttled call is retried and honours Retry-After`() {

        val server = fake(FakeJiraSites.la())
        server.script("/rest/api/3/search/jql", ScriptedResponse(429, mapOf("Retry-After" to "3")))
        val sleeps = mutableListOf<Duration>()

        val issues = client(server, sleeps).searchIssues("project = LA")

        assertThat(issues).hasSize(77)
        assertThat(sleeps).hasSize(1)
        assertThat(sleeps.single()).isGreaterThanOrEqualTo(Duration.ofSeconds(3))
        assertThat(server.requestsTo("/rest/api/3/search/jql").first().authorized).isTrue()

    }


    @Test
    fun `repeated throttling stops after the cap with a clear error`() {

        val server = fake(FakeJiraSites.la())
        server.script("/rest/api/3/search/jql", *Array(10) { ScriptedResponse(429, mapOf("Retry-After" to "0")) })
        val sleeps = mutableListOf<Duration>()

        assertThatThrownBy { client(server, sleeps, maxRetries = 2).searchIssues("project = LA") }
            .isInstanceOf(JiraRequestException::class.java)
            .hasMessageContaining("throttling")
            .hasMessageContaining("429")

        assertThat(server.requestsTo("/rest/api/3/search/jql")).hasSize(3)
        assertThat(sleeps).hasSize(2)

    }


    @Test
    fun `a Retry-After longer than the maximum wait is not waited for`() {

        val server = fake(FakeJiraSites.la())
        server.script("/rest/api/3/search/jql", ScriptedResponse(429, mapOf("Retry-After" to "3600")))
        val sleeps = mutableListOf<Duration>()

        assertThatThrownBy { client(server, sleeps).searchIssues("project = LA") }
            .isInstanceOf(JiraRequestException::class.java)

        assertThat(sleeps).isEmpty()
        assertThat(server.requestsTo("/rest/api/3/search/jql")).hasSize(1)

    }


    @Test
    fun `rejected credentials make one request, raise the credential error and log at error level`(output: CapturedOutput) {

        val server = fake(FakeJiraSites.la())

        assertThatThrownBy { client(server, token = "the-wrong-token").searchIssues("project = LA") }
            .isInstanceOf(JiraCredentialException::class.java)
            .hasMessageContaining("amy can't sign in to Jira")
            .hasMessageContaining("401")
            .hasMessageContaining(FakeJiraServer.DEFAULT_EMAIL)

        assertThat(server.requests).hasSize(1)
        assertThat(output.all).contains("ERROR").contains("rejected amy's credentials")

    }


    @Test
    fun `a 403 is treated like a 401 and never retried`() {

        val server = fake(FakeJiraSites.la())
        server.script("/rest/agile/1.0/board", ScriptedResponse(403))
        val sleeps = mutableListOf<Duration>()

        assertThatThrownBy { client(server, sleeps).boards() }
            .isInstanceOf(JiraCredentialException::class.java)
            .hasMessageContaining("403")

        assertThat(server.requests).hasSize(1)
        assertThat(sleeps).isEmpty()

    }


    @Test
    fun `the token never appears in logs, exception messages or properties`(output: CapturedOutput) {

        val secret = "super-secret-token-9f3a"
        val encoded = Base64.getEncoder().encodeToString("${FakeJiraServer.DEFAULT_EMAIL}:$secret".toByteArray())
        val server = fake(FakeJiraSites.la())
        val client = client(server, token = secret)

        val failure = runCatching { client.searchIssues("project = LA") }.exceptionOrNull()

        assertThat(failure).isInstanceOf(JiraCredentialException::class.java)
        assertThat(failure!!.message).doesNotContain(secret).doesNotContain(encoded)
        assertThat(output.all).doesNotContain(secret).doesNotContain(encoded)
        assertThat(JiraProperties(token = secret).toString()).doesNotContain(secret)

    }


}

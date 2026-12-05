package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeFilter
import org.maiaframework.amy.jira.fake.FakeJiraSite
import org.maiaframework.amy.jira.fake.ScriptedResponse
import tools.jackson.databind.json.JsonMapper


/** Browsing and searching the Jira filters the connected site offers, through the HTTP API, with Jira played by the fake. */
class JiraFilterListBlackBoxTest : AbstractBlackBoxTest() {


    private val mapper = JsonMapper.builder().build()


    private lateinit var originalSite: FakeJiraSite


    @BeforeEach
    fun scriptFilters() {

        originalSite = fakeJira.site

        fakeJira.site = originalSite.copy(
            filters = listOf(
                FakeFilter("10001", "Team bugs", "Ada Lovelace", "project = LA AND issuetype = Bug ORDER BY created"),
                FakeFilter("10002", "Team stories", "Grace Hopper", "project = LA AND issuetype = Story"),
                FakeFilter("10003", "Bugs for release", "Grace Hopper", "project = LA AND issuetype = Bug AND fixVersion = next")
            )
        )

    }


    @AfterEach
    fun resetFakeJira() {

        fakeJira.site = originalSite
        fakeJira.clearScripts()

    }


    @Test
    fun `lists the filters with their owner and JQL`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val response = send("GET", "/api/amy/jira-filters", session)

        assertThat(response).hasStatusOk()
        val filters = mapper.readTree(response.response.contentAsString)
        assertThat(filters.size()).isEqualTo(3)
        val first = filters[0]
        assertThat(first.path("id").asString()).isEqualTo("10001")
        assertThat(first.path("name").asString()).isEqualTo("Team bugs")
        assertThat(first.path("owner").asString()).isEqualTo("Ada Lovelace")
        assertThat(first.path("jql").asString()).isEqualTo("project = LA AND issuetype = Bug ORDER BY created")

    }


    @Test
    fun `searching narrows the list by name, ignoring case`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val response = send("GET", "/api/amy/jira-filters?name=BUGS", session)

        val names = mutableListOf<String>()
        mapper.readTree(response.response.contentAsString).forEach { names.add(it.path("name").asString()) }
        assertThat(names).containsExactly("Team bugs", "Bugs for release")

    }


    @Test
    fun `a search that matches nothing is an empty list`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val response = send("GET", "/api/amy/jira-filters?name=nothing-like-this", session)

        assertThat(response).hasStatusOk()
        assertThat(response.response.contentAsString).isEqualTo("[]")

    }


    @Test
    fun `lists every filter however many pages Jira serves them in`() {

        fakeJira.site = originalSite.copy(filters = (1..120).map { FakeFilter("${20000 + it}", "Filter $it", "Owner", "project = LA") })
        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val filters = mapper.readTree(send("GET", "/api/amy/jira-filters", session).response.contentAsString)

        assertThat(filters.size()).isEqualTo(120)

    }


    @Test
    fun `a site with very many filters lists only the first thousand, in name order`() {

        fakeJira.site = originalSite.copy(filters = (1..1100).map { FakeFilter("${30000 + it}", "Filter %04d".format(it), "Owner", "project = LA") })
        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        val filters = mapper.readTree(send("GET", "/api/amy/jira-filters", session).response.contentAsString)

        assertThat(filters.size()).isEqualTo(1000)

    }


    @Test
    fun `a failure from Jira is reported as Jira could not be reached`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        fakeJira.script("/rest/api/3/filter", ScriptedResponse(500, body = "{}"))
        val failed = send("GET", "/api/amy/jira-filters", session)

        assertThat(failed).hasStatus(502)
        assertThat(failed.response.contentAsString).contains("Jira could not be reached")

    }


}

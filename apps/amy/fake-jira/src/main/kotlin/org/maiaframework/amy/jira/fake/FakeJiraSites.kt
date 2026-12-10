package org.maiaframework.amy.jira.fake

import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue


/** The fixture sites served by the fake. */
object FakeJiraSites {


    private val LA_ALL = FakeFilter("10003", "LA all", "Ada Lovelace", "project = LA")


    /** Shaped like the real `LA` site: one Kanban board with the same columns and status ids, epics filtered out. */
    fun la(): FakeJiraSite = load("la.json").copy(
        filters = listOf(
            FakeFilter("10001", "LA bugs", "Ada Lovelace", "project = LA AND issuetype = Bug ORDER BY created"),
            FakeFilter("10002", "LA stories", "Grace Hopper", "project = LA AND issuetype = Story"),
            LA_ALL
        )
    )


    /** Hand-built edge cases on a small board; see the comments in the fixture file's issue summaries. */
    fun edgeCases(): FakeJiraSite = load("edge-cases.json").copy(
        filters = listOf(
            FakeFilter("30001", "EDG issues", "Ada Lovelace", "project = EDG"),
            FakeFilter("30002", "EDG stories", "Grace Hopper", "project = EDG AND (issuetype = Story)")
        )
    )


    /** A large generated `LA`-shaped site (see [LargeSiteGenerator]), for measuring payload and time, not for ordinary tests. */
    fun large(issueCount: Int = 5_000, seed: Long = 20260601L, now: java.time.Instant? = null): FakeJiraSite =
        (if (now == null) LargeSiteGenerator.generate(issueCount, seed) else LargeSiteGenerator.generate(issueCount, seed, now))
            .copy(filters = listOf(LA_ALL))


    /**
     * An `LA`-shaped site with a year of activity ending at [now], for running the app by hand: most issues are
     * finished, so Throughput, Cycle time, Correctness and Ageing all have something to show. Repeatable for the same
     * [seed], but dated relative to [now], so it never goes stale.
     */
    fun twelveMonths(now: java.time.Instant = java.time.Instant.now(), issueCount: Int = 500, seed: Long = 20261209L): FakeJiraSite =
        LargeSiteGenerator.generate(issueCount, seed, now, spanDays = 365, finishedShare = 0.8)
            .copy(filters = listOf(LA_ALL))


    private fun load(resource: String): FakeJiraSite {

        val stream = FakeJiraSites::class.java.getResourceAsStream("/jira-fixtures/$resource")
            ?: error("Missing fixture /jira-fixtures/$resource")

        return stream.use { jacksonObjectMapper().readValue(it) }

    }


}

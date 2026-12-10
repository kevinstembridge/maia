package org.maiaframework.amy.jira.fake

import java.time.Duration
import java.time.Instant
import java.util.Random


/**
 * Generates a large, repeatable `LA`-shaped site for measuring payload size and backend time: the same board, columns
 * and status ids as the LA fixture, with [issueCount] issues whose histories look like real work. The same [seed]
 * always gives the same site, so two measurements are comparable. Nothing is written to disk; the measurement builds
 * the site in memory.
 *
 * Realistic in the ways that move the numbers: summaries of a believable length, several column changes per issue
 * (including the odd move backwards and the odd skipped column), a mix of finished and open issues, a spread of issue
 * types (a few epics, which the board filter drops), and some issues with long changelogs of other edits.
 */
object LargeSiteGenerator {


    private const val DEFAULT_SEED = 20260601L

    private const val DEFAULT_SPAN_DAYS = 540

    private const val DEFAULT_FINISHED_SHARE = 0.6


    private val DEFAULT_NOW: Instant = Instant.parse("2026-11-01T00:00:00Z")



    /**
     * [now] is the end of the generated history: issues are created over the [spanDays] days before it. The default is
     * a fixed date, so the same seed always gives the same site; pass the current time for dates relative to today.
     * [finishedShare] is the share of issues that are meant to reach Done (those created too recently to get there
     * stay open). The defaults reproduce the measurement site exactly.
     */
    fun generate(
        issueCount: Int = 5_000,
        seed: Long = DEFAULT_SEED,
        now: Instant = DEFAULT_NOW,
        spanDays: Int = DEFAULT_SPAN_DAYS,
        finishedShare: Double = DEFAULT_FINISHED_SHARE
    ): FakeJiraSite {

        val base = FakeJiraSites.la()
        val random = Random(seed)

        val issues = (1..issueCount).map { number -> issue(number, random, now, spanDays, finishedShare) }

        return base.copy(issues = issues)

    }


    private fun issue(number: Int, random: Random, now: Instant, spanDays: Int, finishedShare: Double): FakeIssue {

        val type = issueType(random)
        val created = now.minus(Duration.ofHours((random.nextDouble() * spanDays * 24).toLong()))

        // The path an issue can follow: triage, then the backlog that matches its type, then onwards to done
        val backlog = if (type == "Bug" || type == "Tech Debt") TECH_BACKLOG else FEATURE_BACKLOG
        val path = listOf(listOf(TRIAGE_STATUS, OLD_BACKLOG_STATUS), listOf(backlog), listOf(IN_PROGRESS), listOf(READY_FOR_RELEASE), listOf(CLEANUP), listOf(DONE))

        val finished = random.nextDouble() < finishedShare
        val lastColumn = if (finished) path.lastIndex else random.nextInt(path.lastIndex)  // open issues stop before Done

        val transitions = mutableListOf<FakeTransition>()
        var column = 0
        var status = path[0][random.nextInt(2)]
        var at = created
        transitions.add(FakeTransition(at, null, status))

        var reachedDone = false
        var guard = 0
        while (column < lastColumn && guard++ < 40) {

            at = at.plus(Duration.ofMinutes((-Math.log(1 - random.nextDouble()) * 6 * 24 * 60).toLong() + 30))
            if (at.isAfter(now)) break

            val next = when {
                column > 0 && random.nextDouble() < 0.10 -> column - 1                              // moved back
                random.nextDouble() < 0.15 && column + 2 <= lastColumn -> column + 2                // skipped a column
                else -> column + 1
            }
            val nextStatus = path[next][random.nextInt(path[next].size)]

            // Hopping between the two statuses of the Triage column is a change of status, not of column
            if (column == 0 && random.nextDouble() < 0.2) {
                val other = if (status == TRIAGE_STATUS) OLD_BACKLOG_STATUS else TRIAGE_STATUS
                transitions.add(FakeTransition(at, status, other))
                status = other
                continue
            }

            transitions.add(FakeTransition(at, status, nextStatus))
            status = nextStatus
            column = next
            reachedDone = column == path.lastIndex
        }

        val resolved = if (reachedDone) at else null

        return FakeIssue(
            id = (10_000 + number).toString(),
            key = "LA-$number",
            summary = summary(type, random),
            issueType = type,
            statusId = status,
            created = created,
            resolved = resolved,
            transitions = transitions,
            otherChangelogEntries = if (random.nextDouble() < 0.1) random.nextInt(60) else random.nextInt(6)
        )

    }


    private fun issueType(random: Random): String {

        val roll = random.nextDouble()

        return when {
            roll < 0.30 -> "Bug"
            roll < 0.60 -> "Story"
            roll < 0.80 -> "Task"
            roll < 0.97 -> "Tech Debt"
            else -> "Epic"
        }

    }


    private fun summary(type: String, random: Random): String {

        fun pick(words: List<String>) = words[random.nextInt(words.size)]

        return when (type) {
            "Bug" -> "${pick(SUBJECTS)} ${pick(FAILURES)} when ${pick(CONDITIONS)}"
            "Story" -> "As a ${pick(USERS)} I want to ${pick(ACTIONS)} so that ${pick(GOALS)}"
            "Epic" -> "${pick(SUBJECTS)} programme: ${pick(GOALS)}"
            else -> "${pick(ACTIONS).replaceFirstChar { it.uppercase() }} for ${pick(SUBJECTS)} ${pick(CONDITIONS)}"
        }

    }


    private const val TRIAGE_STATUS = "10013"
    private const val OLD_BACKLOG_STATUS = "10000"
    private const val FEATURE_BACKLOG = "10011"
    private const val TECH_BACKLOG = "10012"
    private const val IN_PROGRESS = "3"
    private const val READY_FOR_RELEASE = "10003"
    private const val CLEANUP = "10004"
    private const val DONE = "10002"


    private val SUBJECTS = listOf(
        "the quarterly report export", "invoice reminders", "the customer search page", "single sign-on", "the nightly import",
        "the pricing calculator", "order confirmation emails", "the audit log viewer", "bulk user updates", "the mobile checkout"
    )

    private val FAILURES = listOf(
        "times out", "shows the wrong total", "loses the user's changes", "returns an error page", "duplicates rows", "ignores the selected filter"
    )

    private val CONDITIONS = listOf(
        "the date range spans a year end", "more than a thousand rows are selected", "the user has two active sessions",
        "a currency other than the default is used", "the request arrives during the nightly backup", "the name contains an accent"
    )

    private val USERS = listOf("finance analyst", "support agent", "account manager", "warehouse supervisor", "customer", "administrator")

    private val ACTIONS = listOf(
        "export the filtered results", "approve several requests at once", "see the history of a change", "reset a locked account",
        "split an order across two deliveries", "schedule a recurring report"
    )

    private val GOALS = listOf(
        "I can finish month end without a spreadsheet", "nothing is processed twice", "the team sees problems before customers do",
        "support does not need a developer for routine fixes", "audits take hours instead of days"
    )


}

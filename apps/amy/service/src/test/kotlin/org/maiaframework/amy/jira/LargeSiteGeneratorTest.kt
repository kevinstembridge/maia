package org.maiaframework.amy.jira

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeJiraSites


/** The large site used for measurement is repeatable and shaped like real work. */
class LargeSiteGeneratorTest {


    @Test
    fun `the same seed gives the same site`() {

        val first = FakeJiraSites.large(500, seed = 1)
        val second = FakeJiraSites.large(500, seed = 1)
        val other = FakeJiraSites.large(500, seed = 2)

        assertThat(first.issues).isEqualTo(second.issues)
        assertThat(first.issues).isNotEqualTo(other.issues)

    }


    @Test
    fun `it has the requested number of issues with a believable mix and several changes each`() {

        val site = FakeJiraSites.large(5_000)

        assertThat(site.issues).hasSize(5_000)
        assertThat(site.issues.map { it.key }.toSet()).hasSize(5_000)

        val finished = site.issues.count { it.statusId == "10002" }
        assertThat(finished).isBetween(2_000, 3_800)
        assertThat(site.issues.count { it.statusId != "10002" }).isGreaterThan(1_000)

        assertThat(site.issues.map { it.issueType }.toSet()).contains("Bug", "Story", "Task", "Tech Debt", "Epic")
        assertThat(site.issues.map { it.transitions.size }.average()).isBetween(3.0, 10.0)

        // Every history is in time order and ends in the issue's current status
        site.issues.forEach { issue ->
            assertThat(issue.transitions.map { it.at }).isSorted()
            assertThat(issue.transitions.last().toStatusId).isEqualTo(issue.statusId)
        }

    }


}

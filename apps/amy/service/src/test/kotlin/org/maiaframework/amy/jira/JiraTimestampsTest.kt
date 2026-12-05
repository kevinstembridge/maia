package org.maiaframework.amy.jira

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant


class JiraTimestampsTest {


    @Test
    fun `Jira's ISO text with an offset without a colon is parsed`() {

        assertThat(JiraTimestamps.parse("2026-03-02T09:15:00.000+0000")).isEqualTo(Instant.parse("2026-03-02T09:15:00Z"))
        assertThat(JiraTimestamps.parse("2026-03-02T10:15:00.000+0100")).isEqualTo(Instant.parse("2026-03-02T09:15:00Z"))

    }


    @Test
    fun `standard ISO text with a colon in the offset is parsed`() {

        assertThat(JiraTimestamps.parse("2026-03-02T09:15:00.000+00:00")).isEqualTo(Instant.parse("2026-03-02T09:15:00Z"))

    }


    @Test
    fun `the bulk changelog's epoch milliseconds are parsed`() {

        assertThat(JiraTimestamps.parse("1749080124560")).isEqualTo(Instant.ofEpochMilli(1749080124560L))

    }


}

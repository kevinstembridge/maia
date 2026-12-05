package org.maiaframework.amy.project

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


class ScopeJqlTest {


    @Test
    fun `a trailing ORDER BY is removed in any case`() {

        assertThat(ScopeJql.of("project = LA ORDER BY created DESC")).isEqualTo("project = LA")
        assertThat(ScopeJql.of("project = LA order   by created")).isEqualTo("project = LA")

    }


    @Test
    fun `an ORDER BY after a line break is removed with everything after it`() {

        assertThat(ScopeJql.of("project = LA\nORDER BY created\nDESC, key ASC")).isEqualTo("project = LA")
        assertThat(ScopeJql.of("project = LA\r\nOrder\nBy created")).isEqualTo("project = LA")

    }


    @Test
    fun `text inside a quoted string is left alone`() {

        assertThat(ScopeJql.of("summary ~ \"order by date\" AND project = LA ORDER BY key"))
            .isEqualTo("summary ~ \"order by date\" AND project = LA")
        assertThat(ScopeJql.of("summary ~ 'order by' ORDER BY key")).isEqualTo("summary ~ 'order by'")
        assertThat(ScopeJql.of("summary ~ \"say \\\"order by\\\" now\"")).isEqualTo("summary ~ \"say \\\"order by\\\" now\"")

    }


    @Test
    fun `a word that merely ends in order is not an ORDER BY`() {

        assertThat(ScopeJql.of("labels = reorder by hand")).isEqualTo("labels = reorder by hand")

    }


    @Test
    fun `nothing left after removing ORDER BY means no scope`() {

        assertThat(ScopeJql.of("ORDER BY created")).isNull()
        assertThat(ScopeJql.of("   ")).isNull()

    }


    @Test
    fun `currentUser is found with any spacing and case`() {

        assertThat(ScopeJql.usesCurrentUser("assignee = CURRENTUSER ( )")).isTrue()
        assertThat(ScopeJql.usesCurrentUser("assignee = currentUserName")).isFalse()

    }


}

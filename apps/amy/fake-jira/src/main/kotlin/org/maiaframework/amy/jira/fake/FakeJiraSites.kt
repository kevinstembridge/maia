package org.maiaframework.amy.jira.fake

import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue


/** The fixture sites served by the fake. */
object FakeJiraSites {


    /** Shaped like the real `LA` site: one Kanban board with the same columns and status ids, epics filtered out. */
    fun la(): FakeJiraSite = load("la.json")


    /** Hand-built edge cases on a small board; see the comments in the fixture file's issue summaries. */
    fun edgeCases(): FakeJiraSite = load("edge-cases.json")


    private fun load(resource: String): FakeJiraSite {

        val stream = FakeJiraSites::class.java.getResourceAsStream("/jira-fixtures/$resource")
            ?: error("Missing fixture /jira-fixtures/$resource")

        return stream.use { jacksonObjectMapper().readValue(it) }

    }


}

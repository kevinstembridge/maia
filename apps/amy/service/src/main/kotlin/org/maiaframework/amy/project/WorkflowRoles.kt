package org.maiaframework.amy.project


/**
 * The roles a project's admin marks on the bound board's columns (ADR-0015): one Triage column, one or more Backlog
 * columns and one Done column. Every other column is a Started column. Columns are held by name (ADR-0010).
 */
data class WorkflowRoles(
    val triageColumn: String,
    val backlogColumns: List<String>,
    val doneColumn: String
) {

    fun isStarted(column: String): Boolean {

        return column != this.triageColumn && column !in this.backlogColumns && column != this.doneColumn

    }


    /** The outcome of checking the waiting marks of a save: the marks to store, or the first reason they are refused. */
    data class WaitingMarks(val kept: List<String>, val violation: String?)


    companion object {

        const val DONE_MEANS_DONE_MESSAGE = "Done means Done: work needed after it should be raised as a new work item"


        /**
         * The rule for Waiting columns (GLOSSARY): only a Started column may be marked. [requested] are the marks
         * sent, [stored] those the project already holds. A requested mark on a column that is now the Triage,
         * Backlog or Done column is dropped without complaint when it was already stored (the admin re-marked it),
         * and refused otherwise. A stored mark on a column the board no longer has is kept and has no effect; a new
         * mark on such a column is refused. [columns] are the board's column names in order.
         */
        fun waitingMarks(columns: List<String>, roles: WorkflowRoles, requested: List<String>, stored: List<String>): WaitingMarks {

            val kept = mutableListOf<String>()

            for (column in requested) {
                val onBoard = column in columns
                when {
                    onBoard && roles.isStarted(column) -> kept.add(column)
                    !onBoard && column in stored -> kept.add(column)
                    onBoard && column in stored -> Unit
                    onBoard -> return WaitingMarks(emptyList(), "The column '$column' is not a Started column, so it cannot be a Waiting column.")
                    else -> return WaitingMarks(emptyList(), "The Waiting column '$column' is not a column of the board.")
                }
            }

            return WaitingMarks(kept, null)

        }


        /**
         * The one rule that decides whether roles are valid for a board. The project form holds the same rule and
         * the same messages; this one is the authority. [columns] are the board's column names in order, those with
         * no statuses already left out. Returns the first violation as a message a person can act on, or null when
         * the roles are valid. [allowNoBacklog] is for reading a stored project, where Backlog columns the board has
         * lost are reported separately.
         */
        fun violation(columns: List<String>, roles: WorkflowRoles, allowNoBacklog: Boolean = false): String? {

            val triage = roles.triageColumn
            val backlog = roles.backlogColumns
            val done = roles.doneColumn

            if (triage.isBlank()) return "Choose the Triage column."
            if (backlog.isEmpty() && !allowNoBacklog) return "Choose at least one Backlog column."
            if (done.isBlank()) return "Choose the Done column."

            val named = listOf("Triage" to listOf(triage), "Backlog" to backlog, "Done" to listOf(done))
            named.forEach { (role, names) ->
                names.firstOrNull { it !in columns }?.let { return "The $role column '$it' is not a column of the board." }
            }

            val taken = mutableMapOf<String, String>()
            named.forEach { (role, names) ->
                names.forEach { name ->
                    val other = taken.put(name, role)
                    if (other != null) {
                        return if (other == role) {
                            "The $role column '$name' is chosen twice."
                        } else {
                            "The column '$name' cannot be both the $other column and the $role column."
                        }
                    }
                }
            }

            val triageIndex = columns.indexOf(triage)
            val backlogIndexes = backlog.map { columns.indexOf(it) }.sorted()
            val doneIndex = columns.indexOf(done)

            if (backlogIndexes.any { it < triageIndex }) return "The Backlog columns must come after the Triage column."
            if (triageIndex != 0) return "The Triage column must be the first column of the board that has statuses."
            if (backlogIndexes.withIndex().any { (position, index) -> index != position + 1 }) {
                return "The Backlog columns must follow the Triage column with no Started column between them."
            }
            if (doneIndex != columns.size - 1) return DONE_MEANS_DONE_MESSAGE

            val firstStarted = 1 + backlogIndexes.size
            if (firstStarted >= doneIndex) return "The board needs at least one Started column between the Backlog columns and the Done column."

            return null

        }

    }

}

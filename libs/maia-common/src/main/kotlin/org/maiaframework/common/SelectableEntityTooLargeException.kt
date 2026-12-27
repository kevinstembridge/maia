package org.maiaframework.common


/** Thrown when a Selectable Entity has more records than its list may hold (ADR-0019). */
class SelectableEntityTooLargeException(
    val entityName: String,
    val maxRows: Int
) : MaxRowsExceededException(
    "The Selectable Entity $entityName has more records than its maxRows limit of $maxRows, " +
            "so its list cannot be loaded. Raise maxRows in the spec or use a typeahead instead."
)

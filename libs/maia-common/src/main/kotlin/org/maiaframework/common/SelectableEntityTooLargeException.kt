package org.maiaframework.common

import java.util.UUID


/** Thrown when a Selectable Entity has more records than its list may hold (ADR-0019). */
class SelectableEntityTooLargeException private constructor(
    val entityName: String,
    val maxRows: Int,
    whichRecords: String
) : MaxRowsExceededException(
    "The Selectable Entity $entityName has more records$whichRecords than its maxRows limit of $maxRows, " +
            "so its list cannot be loaded. Raise maxRows in the spec or use a typeahead instead."
) {


    constructor(entityName: String, maxRows: Int) : this(entityName, maxRows, whichRecords = "")


    /** For one list of a split Selectable Entity (ADR-0020): that of the record [referencedId], which [byFieldName] refers to. */
    constructor(
        entityName: String,
        byFieldName: String,
        referencedId: UUID,
        maxRows: Int
    ) : this(entityName, maxRows, whichRecords = " for $byFieldName $referencedId")


}

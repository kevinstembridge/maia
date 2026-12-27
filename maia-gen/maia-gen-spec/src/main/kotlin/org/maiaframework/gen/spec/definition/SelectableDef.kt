package org.maiaframework.gen.spec.definition


/**
 * An Entity's declaration that it is a Selectable Entity (ADR-0019).
 *
 * @property authority the authority needed to read the list, or null if any authenticated user may read it
 * @property maxRows the most records the list may hold; more than this fails population instead of being truncated
 */
data class SelectableDef(
    val authority: AuthorityDef? = null,
    val maxRows: Int = DEFAULT_MAX_ROWS
) {


    companion object {

        const val DEFAULT_MAX_ROWS = 1_000

    }


}

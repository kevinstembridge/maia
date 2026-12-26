package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityHierarchy


/**
 * The SQL condition that restricts the shared table to the rows of a subtype and its descendants at any depth. It is null
 * for the root of a hierarchy, which covers every row, and so for an Entity outside one.
 */
fun EntityHierarchy.subtypeRowsCondition(column: String = "type_discriminator"): String? {

    if (this.entityDef.isRootEntity) {
        return null
    }

    val discriminators = this.typeDiscriminators().map { "'$it'" }

    return when (discriminators.size) {
        0 -> null
        1 -> "$column = ${discriminators.single()}"
        else -> "$column in (${discriminators.joinToString(", ")})"
    }

}

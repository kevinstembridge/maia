package org.maiaframework.gen.renderers

import org.maiaframework.domain.types.TypeDiscriminator
import org.maiaframework.gen.spec.definition.EntityHierarchy


/**
 * The SQL condition that restricts the shared table to the rows of a subtype and its descendants at any depth. It is null
 * for the root of a hierarchy, which covers every row, and so for an Entity outside one.
 */
fun EntityHierarchy.subtypeRowsCondition(column: String = "type_discriminator"): String? {

    if (this.entityDef.isRootEntity) {
        return null
    }

    return typeDiscriminatorPredicate(column, this.typeDiscriminators())

}


/** The SQL condition that the column holds one of the type discriminators, or null if there are none. */
fun typeDiscriminatorPredicate(column: String, discriminators: Collection<TypeDiscriminator>): String? {

    return when (discriminators.size) {
        0 -> null
        1 -> "$column = '${discriminators.single()}'"
        else -> "$column in (${discriminators.joinToString(", ") { "'$it'" }})"
    }

}

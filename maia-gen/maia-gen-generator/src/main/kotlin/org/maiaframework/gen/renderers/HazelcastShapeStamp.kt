package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.EntityRefFieldType
import java.security.MessageDigest


/**
 * Identifies the shape of a DTO stored in a Hazelcast map: a hash of its name (the compact type name) and the names,
 * types and nullability of its fields, including those of embedded entity refs.
 */
fun shapeStampOf(dtoDef: ClassDef): String {

    val description = "${dtoDef.uqcn}|" + describe(dtoDef.allFieldsSorted)

    val digest = MessageDigest.getInstance("SHA-256").digest(description.toByteArray())

    return digest.take(8).joinToString("") { "%02x".format(it) }

}


private fun describe(fields: List<ClassFieldDef>): String {

    return fields.joinToString(";") { field ->

        val type = field.fieldType

        val nested = if (type is EntityRefFieldType) "{" + describe(type.entityRefDef.dtoDef.allFieldsSorted) + "}" else ""

        "${field.classFieldName}:${field.fqcn}:${field.nullable}$nested"

    }

}

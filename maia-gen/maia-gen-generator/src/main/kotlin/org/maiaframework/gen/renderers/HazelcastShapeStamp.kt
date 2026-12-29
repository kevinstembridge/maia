package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.EntityRefFieldType
import java.security.MessageDigest


/**
 * Identifies the shape of a DTO stored in a Hazelcast map: a hash of its name (the compact type name) and the names,
 * types and nullability of its fields, including those of embedded entity refs.
 */
fun shapeStampOf(dtoDef: ClassDef): String {

    return stampOf(descriptionOf(dtoDef))

}


/**
 * Identifies the shape of the list of a Selectable Entity (ADR-0019). An Entity ref calls its fields `displayName` and
 * `shortcode` whichever Entity fields supply them, so the names of those fields are part of the shape too. So is the
 * foreign key that splits the Entity (ADR-0020), because it decides the keys of the map.
 */
fun shapeStampOf(selectOptionsDef: SelectOptionsDef): String {

    val entityRefDef = selectOptionsDef.entityRefDef

    val sources = "displayName=${entityRefDef.displayNameEntityFieldDef.classFieldName};" +
            "shortcode=${entityRefDef.shortcodeEntityFieldDef?.classFieldName}"

    val split = selectOptionsDef.splitByFieldDef
        ?.let { ";by=${it.classFieldName}:${it.foreignKeyFieldDef!!.foreignEntityBaseName}" }
        .orEmpty()

    return stampOf("${descriptionOf(entityRefDef.dtoDef)}|$sources$split")

}


private fun descriptionOf(dtoDef: ClassDef): String = "${dtoDef.uqcn}|" + describe(dtoDef.allFieldsSorted)


private fun stampOf(description: String): String {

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

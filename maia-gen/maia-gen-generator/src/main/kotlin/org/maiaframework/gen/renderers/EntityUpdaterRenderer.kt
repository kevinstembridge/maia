package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.ConstructorArg
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.util.Optional

class EntityUpdaterRenderer(private val entityDef: EntityDef) : AbstractKotlinRenderer(entityDef.entityUpdaterClassDef) {


    init {

        val fieldUpdatesType = FieldTypes.list(FieldTypes.byFqcn(Fqcns.MAIA_FIELD_UPDATE))

        val constructorFields = mutableListOf<ClassFieldDef>()

        val fieldsClassFieldDef = aClassField("fields", fieldUpdatesType).build()

        constructorFields.add(fieldsClassFieldDef)

        if (entityDef.hasCompositePrimaryKey) {

            constructorFields.add(aClassField("primaryKey", entityDef.entityPkClassDef.fieldType).build())

        } else {

            val primaryKeyClassFieldDefs = this.entityDef.primaryKeyFields.map { fieldDef ->
                aClassField(fieldDef.classFieldName, fieldDef.fieldType).build()
            }

            constructorFields.addAll(primaryKeyClassFieldDefs)

        }

        if (entityDef.versioned.value) {

            val versionClassFieldDef = aClassField("version", FieldTypes.long).build()

            constructorFields.add(versionClassFieldDef)

        }

        setConstructorArgs(constructorFields.map { ConstructorArg(it) })

    }


    override fun renderCallToSuperConstructor(superclassDef: ClassDef) {

        if (entityDef.versioned.value) {
            appendLine("(id, version, fields)")
        } else {
            appendLine("(id, null, fields)")
        }

    }


    override fun renderPreClassFields() {

        val pkPrefix = if (entityDef.hasCompositePrimaryKey) "primaryKey." else ""

        blankLine()
        blankLine()
        appendLine("    val primaryKeyMap = mapOf(")

        this.entityDef.primaryKeyFields.forEach { fieldDef ->
            appendLine("        \"${fieldDef.classFieldName}\" to ${pkPrefix}${fieldDef.classFieldName},")
        }

        appendLine("    )")

    }

    override fun renderFunctions() {

        // TODO Only render for Mongo entities
//        renderToBsonMethod()


    }


    private fun renderToBsonMethod() {

        addImportFor(Fqcns.BSON)
        addImportFor(Fqcns.BSON_DOCUMENT)
        addImportFor(Optional::class.java)

        blankLine()
        blankLine()
        appendLine("    fun toBson(fieldConverter: ${this.entityDef.entityFieldConverterClassDef.uqcn}): Bson {")
        blankLine()
        appendLine("        val setFieldsDocument = Document()")
        appendLine("        val unsetFieldsDocument = Document()")
        blankLine()
        appendLine("        this.fields.forEach { fieldUpdate -> ")
        blankLine()
        appendLine("            val fieldValue = fieldUpdate.value")
        appendLine("            val collectionFieldName = fieldUpdate.dbColumnName")
        blankLine()
        appendLine("            if (fieldValue == null) {")
        blankLine()
        appendLine("                unsetFieldsDocument.put(collectionFieldName, \"\")")
        blankLine()
        appendLine("            } else if (fieldValue is Optional<*>) {")
        blankLine()
        appendLine("                if (fieldValue.isPresent) {")
        appendLine("                    setFieldsDocument.put(collectionFieldName, fieldConverter.convert(collectionFieldName, fieldValue.get()))")
        appendLine("                } else {")
        appendLine("                    unsetFieldsDocument.put(collectionFieldName, \"\")")
        appendLine("                }")
        blankLine()
        appendLine("            } else {")
        blankLine()
        appendLine("                setFieldsDocument.put(collectionFieldName, fieldConverter.convert(collectionFieldName, fieldValue))")
        blankLine()
        appendLine("            }")
        blankLine()
        appendLine("        }")
        blankLine()
        appendLine("        val document = Document()")
        blankLine()
        appendLine("        if (setFieldsDocument.isNotEmpty()) {")
        appendLine("            document.put(\"\\\$set\", setFieldsDocument)")
        appendLine("        }")
        blankLine()
        appendLine("        if (unsetFieldsDocument.isNotEmpty()) {")
        appendLine("            document.put(\"\\\$unset\", unsetFieldsDocument)")
        appendLine("        }")
        blankLine()
        appendLine("        return document")
        blankLine()
        appendLine("    }")

    }


    override fun renderCompanionObject() {

        blankLine()
        blankLine()
        appendLine("    companion object {")
        renderCompanionObjectBody()
        blankLine()
        blankLine()
        appendLine("    }")

    }


    private fun renderCompanionObjectBody() {

        renderCompanionObjectFunctions()

    }


    private fun renderCompanionObjectFunctions() {

        `render function forPrimaryKey`()

    }


    private fun `render function forPrimaryKey`() {

        if (this.entityDef.versioned.value) {

            blankLine()
            blankLine()
            appendLine("        fun forPrimaryKey(")

            if (entityDef.hasCompositePrimaryKey) {

                appendLine("            primaryKey: ${entityDef.entityPkClassDef.uqcn},")

            } else {

                this.entityDef.primaryKeyClassFields.forEach { fieldDef ->
                    appendLine("            ${fieldDef.classFieldName}: ${fieldDef.fieldType.unqualifiedToString},")
                }

            }

            appendLine("            version: Long,")
            appendLine("            init: Builder.() -> Unit")
            appendLine("        ): ${entityDef.entityUpdaterClassDef.uqcn} {")
            blankLine()
            appendLine("            val builder = Builder(")

            if (entityDef.hasCompositePrimaryKey) {

                appendLine("                primaryKey,")

            } else {

                this.entityDef.primaryKeyClassFields.forEach { fieldDef ->
                    appendLine("                ${fieldDef.classFieldName},")
                }

            }

            appendLine("                version")
            appendLine("            )")
            appendLine("            builder.init()")
            appendLine("            return builder.build()")
            blankLine()
            appendLine("        }")

        } else {

            blankLine()
            blankLine()
            appendLine("        fun forPrimaryKey(")

            if (entityDef.hasCompositePrimaryKey) {

                appendLine("            primaryKey: ${entityDef.entityPkClassDef.uqcn},")

            } else {

                this.entityDef.primaryKeyClassFields.forEach { fieldDef ->
                    appendLine("            ${fieldDef.classFieldName}: ${fieldDef.fieldType.unqualifiedToString},")
                }

            }

            appendLine("            init: Builder.() -> Unit")
            appendLine("        ): ${entityDef.entityUpdaterClassDef.uqcn} {")
            blankLine()
            appendLine("            val builder = Builder(${primaryKeyArgumentNames().joinToString(", ")})")
            appendLine("            builder.init()")
            appendLine("            return builder.build()")
            blankLine()
            appendLine("        }")

        }

    }


    /** The names under which the Updater and its Builder hold the primary key. */
    private fun primaryKeyArgumentNames(): List<String> =
        if (entityDef.hasCompositePrimaryKey) {
            listOf("primaryKey")
        } else {
            entityDef.primaryKeyClassFields.map { it.classFieldName.value }
        }


    override fun renderInnerClasses() {

        addImportFor(Fqcns.MAIA_FIELD_UPDATE)

        val fieldNamesAndTypesCsv = this.entityDef.primaryKeyClassFields.joinToString(", ") { fieldDef ->
            "val ${fieldDef.classFieldName}: ${fieldDef.fieldType.unqualifiedToString}"
        }

        blankLine()
        blankLine()
        appendLine("    class Builder(")

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("        val primaryKey: ${entityDef.entityPkClassDef.uqcn},")
        } else {

            this.entityDef.primaryKeyClassFields.forEach { fieldDef ->
                appendLine("        val ${fieldDef.classFieldName}: ${fieldDef.fieldType.unqualifiedToString},")
            }

        }

        if (entityDef.versioned.value) {

            appendLine("        val version: Long")

        }

        appendLine("    ) {")

        blankLine()
        blankLine()
        appendLine("        private val fields = mutableListOf<FieldUpdate>()")
        blankLine()
        blankLine()
        appendLine("        fun build(): ${classDef.uqcn} {")
        blankLine()

        if (entityDef.versioned.value) {

            appendLine("            return ${classDef.uqcn}(")
            appendLine("                this.fields,")

            if (entityDef.hasCompositePrimaryKey) {

                appendLine("                this.primaryKey,")

            } else {

                this.entityDef.primaryKeyClassFields.forEach { fieldDef ->
                    appendLine("                this.${fieldDef.classFieldName},")
                }

            }

            appendLine("                this.version")
            appendLine("            )")

        } else {
            val primaryKeyArguments = primaryKeyArgumentNames().joinToString(", ") { "this.$it" }
            appendLine("            return ${classDef.uqcn}(this.fields, $primaryKeyArguments)")
        }

        blankLine()
        appendLine("        }")

        this.entityDef.allFieldsForEntityUpdaters.forEach { fieldDef ->

            val classFieldDef = fieldDef.classFieldDef
            val classFieldName = classFieldDef.classFieldName
            val tableColumnName = fieldDef.dbColumnFieldDef.tableColumnName

            addImportFor(classFieldDef.fieldType)

            blankLine()
            blankLine()
            appendLine("        fun $classFieldName($classFieldName: ${classFieldDef.unqualifiedToString}) {")
            blankLine()
            appendLine("            this.fields.add(FieldUpdate(\"$classFieldName\", \"$tableColumnName\", $classFieldName))")
            blankLine()
            appendLine("        }")

        }

        blankLine()
        blankLine()
        appendLine("    }")

    }


}

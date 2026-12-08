package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
import org.maiaframework.gen.spec.definition.lang.IntTypeFieldType
import org.maiaframework.gen.spec.definition.lang.IntValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.LongTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringFieldType
import org.maiaframework.gen.spec.definition.lang.StringTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.UrlFieldType
import org.maiaframework.gen.spec.definition.validation.EmailConstraintDef
import org.maiaframework.gen.spec.definition.validation.LengthConstraintDef
import org.maiaframework.gen.spec.definition.validation.MaxConstraintDef
import org.maiaframework.gen.spec.definition.validation.MinConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotBlankConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotEmptyConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotNullConstraintDef
import org.maiaframework.gen.spec.definition.validation.UrlConstraintDef


/**
 * Renders the Entity validator: a plain class with no Spring annotation whose `validate(entity)` returns a
 * ValidationResult holding every field-local Violation. Branches on the constraint kind; the constraint
 * definitions stay pure data.
 *
 * Skipped here on purpose: NotNull on non-null fields (the compiler guarantees it), and the enum and period
 * parse checks (settled by the type system and reported by the request DTO stage).
 */
class EntityValidatorRenderer(
    private val entityDef: EntityDef
) : AbstractKotlinRenderer(
    entityDef.entityValidatorClassDef
) {


    init {

        this.entityDef.validatorUniqueIndexDefs.forEach { index ->
            addConstructorArg(ClassFieldDef.aClassField(entityDef.uniqueLookupFieldName(index), entityDef.uniqueLookupClassDef(index).fqcn).privat().build())
        }

        this.entityDef.validatorForeignKeyFieldDefs.forEach { field ->
            addConstructorArg(ClassFieldDef.aClassField(entityDef.foreignKeyExistsLookupFieldName(field), entityDef.foreignKeyExistsLookupClassDef(field).fqcn).privat().build())
        }

    }


    override fun renderFunctions() {

        addImportFor("org.maiaframework.common.entityvalidation.ConstraintKind")
        addImportFor("org.maiaframework.common.entityvalidation.ValidationResult")
        addImportFor("org.maiaframework.common.entityvalidation.Violation")
        addImportFor(this.entityDef.entityFqcn)

        val entityUqcn = this.entityDef.entityUqcn

        blankLine()
        blankLine()
        appendLine("    fun validate(entity: $entityUqcn): ValidationResult {")
        blankLine()
        appendLine("        val violations = mutableListOf<Violation>()")

        this.entityDef.allEntityFieldsSorted.forEach { renderFieldChecks(it) }

        this.entityDef.validatorUniqueIndexDefs.filter { it.isMultiField }.forEach { renderMultiFieldUniqueCheck(it) }

        blankLine()
        appendLine("        return ValidationResult.of(violations)")
        blankLine()
        appendLine("    }")

    }


    /**
     * A multi-field unique index clash is about the combination, so it is an object-level Violation: no field,
     * the field names as parameters. A nullable member that is null skips the check, as the database treats
     * nulls in a unique index as distinct.
     */
    private fun renderMultiFieldUniqueCheck(index: DatabaseIndexDef) {

        val fields = index.indexDef.entityFieldDefs
        val lookup = this.entityDef.uniqueLookupFieldName(index)
        val primaryKey = if (this.entityDef.hasCompositePrimaryKey) "entity.primaryKey" else "entity.${this.entityDef.primaryKeyClassFields.single().classFieldName}"
        val names = fields.map { it.classFieldName.value }
        val labels = fields.map { field -> (field.classFieldDef.displayName?.value ?: field.classFieldName.value).replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") }
        val nullChecks = fields.filter { it.nullable }.map { "${it.classFieldName} != null" }
        val arguments = names.joinToString(", ") { "entity.$it" }
        val takenTest = "this.$lookup.isTaken($arguments, $primaryKey)"
        val test = (nullChecks.map { "entity.${it}" } + takenTest).joinToString(" && ")
        val parameters = "mapOf(\"fields\" to listOf(${names.joinToString(", ") { "\"$it\"" }}))"
        val message = "${labels.joinToString(" and ")} combination is already in use"

        blankLine()
        appendLine("        if ($test) { violations.add(Violation(ConstraintKind.UNIQUE, null, $parameters, \"$message\")) }")

    }


    private fun renderFieldChecks(field: EntityFieldDef) {

        val constraints = field.classFieldDef.validationConstraints
        val nullable = field.nullable
        val checks = mutableListOf<String>()
        val name = field.classFieldName.value
        val label = (field.classFieldDef.displayName?.value ?: name).replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")

        fun violation(kind: String, parameters: String, message: String) =
            "violations.add(Violation(ConstraintKind.$kind, \"$name\", $parameters, \"$label $message\"))"

        val isText = isTextLike(field)
        val wrapped = field.fieldType is StringTypeFieldType || field.fieldType is StringValueClassFieldType
            || field.fieldType is IntTypeFieldType || field.fieldType is IntValueClassFieldType
            || field.fieldType is LongTypeFieldType
        // rules on a microtype or value class apply to its underlying value, named `raw`
        val v = if (wrapped) "raw" else "value"

        fun requireText(kind: String) {
            check(isText) {
                "Entity validator for ${this.entityDef.entityBaseName}: $kind constraint on field '$name' of type ${field.fieldType} is not supported yet; only plain string fields are."
            }
        }

        if (nullable && constraints.any { it is NotNullConstraintDef }) {
            checks.add("if (value == null) { ${violation("NOT_NULL", "emptyMap()", "must not be null")} }")
        }

        if (constraints.any { it is NotBlankConstraintDef } && isTextLike(field)) {
            requireText("NotBlank")
            val test = if (nullable) "$v == null || $v.isBlank()" else "$v.isBlank()"
            checks.add("if ($test) { ${violation("NOT_BLANK", "emptyMap()", "must not be blank")} }")
        }

        if (constraints.any { it is NotEmptyConstraintDef }) {
            requireText("NotEmpty")
            val test = if (nullable) "$v == null || $v.isEmpty()" else "$v.isEmpty()"
            checks.add("if ($test) { ${violation("NOT_EMPTY", "emptyMap()", "must not be empty")} }")
        }

        constraints.filterIsInstance<LengthConstraintDef>().firstOrNull()?.takeIf { isTextLike(field) }?.let { length ->
            requireText("Length")
            val min = length.min
            val max = length.max
            val bounds = listOfNotNull(min?.let { "$v.length < ${it}L" }, max?.let { "$v.length > ${it}L" }).joinToString(" || ")
            if (bounds.isNotEmpty()) {
                val parameters = "mapOf(" + listOfNotNull(min?.let { "\"min\" to ${it}L" }, max?.let { "\"max\" to ${it}L" }).joinToString(", ") + ")"
                val message = when {
                    min != null && max != null -> "length must be between $min and $max"
                    min != null -> "length must be at least $min"
                    else -> "length must be at most $max"
                }
                val test = if (nullable) "$v != null && ($bounds)" else bounds
                checks.add("if ($test) { ${violation("LENGTH", parameters, message)} }")
            }
        }

        constraints.filterIsInstance<MinConstraintDef>().firstOrNull()?.let { min ->
            val bound = numericLiteral(field, min.minValue)
            val test = if (nullable) "$v != null && $v < $bound" else "$v < $bound"
            checks.add("if ($test) { ${violation("MIN", "mapOf(\"value\" to ${min.minValue}L)", "must be at least ${min.minValue}")} }")
        }

        constraints.filterIsInstance<MaxConstraintDef>().firstOrNull()?.let { max ->
            val bound = numericLiteral(field, max.maxValue)
            val test = if (nullable) "$v != null && $v > $bound" else "$v > $bound"
            checks.add("if ($test) { ${violation("MAX", "mapOf(\"value\" to ${max.maxValue}L)", "must be at most ${max.maxValue}")} }")
        }

        if (constraints.any { it is EmailConstraintDef }) {
            requireText("Email")
            addImportFor("org.maiaframework.common.entityvalidation.isValidEmail")
            checks.add("if (!isValidEmail($v)) { ${violation("EMAIL", "emptyMap()", "must be a valid email address")} }")
        }

        if (constraints.any { it is UrlConstraintDef }) {
            requireText("Url")
            addImportFor("org.maiaframework.common.entityvalidation.isValidUrl")
            checks.add("if (!isValidUrl($v)) { ${violation("URL", "emptyMap()", "must be a valid URL")} }")
        }

        this.entityDef.validatorUniqueIndexDefs.firstOrNull { !it.isMultiField && it.indexDef.classFieldDefs.single().classFieldName == field.classFieldName }?.let { index ->
            val lookup = this.entityDef.uniqueLookupFieldName(index)
            val primaryKey = if (this.entityDef.hasCompositePrimaryKey) "entity.primaryKey" else "entity.${this.entityDef.primaryKeyClassFields.single().classFieldName}"
            val test = if (nullable) "value != null && this.$lookup.isTaken(value, $primaryKey)" else "this.$lookup.isTaken(value, $primaryKey)"
            checks.add("if ($test) { ${violation("UNIQUE", "emptyMap()", "is already in use")} }")
        }

        if (field in this.entityDef.validatorForeignKeyFieldDefs) {
            val lookup = this.entityDef.foreignKeyExistsLookupFieldName(field)
            val test = if (nullable) "value != null && !this.$lookup.${field.classFieldName}Exists(value)" else "!this.$lookup.${field.classFieldName}Exists(value)"
            checks.add("if ($test) { ${violation("FOREIGN_KEY", "emptyMap()", "must reference an existing record")} }")
        }

        if (checks.isNotEmpty()) {
            blankLine()
            appendLine("        entity.$name.let { value ->")
            if (wrapped && checks.any { it.contains("raw") }) {
                appendLine("            val raw = value${if (nullable) "?" else ""}.value")
            }
            checks.forEach { appendLine("            $it") }
            appendLine("        }")
        }

    }


    /** Text constraints only make sense on string-valued fields; enum, period, uuid and similar are skipped. */
    private fun isTextLike(field: EntityFieldDef): Boolean {

        return field.fieldType.let {
            it is StringFieldType || it is UrlFieldType || it is StringTypeFieldType || it is StringValueClassFieldType
        }

    }


    private fun numericLiteral(field: EntityFieldDef, bound: Long): String {

        return when (field.fieldType.unwrap()) {
            is IntFieldType, is LongFieldType -> "${bound}L"
            is DoubleFieldType -> "$bound.0"
            is BigDecimalFieldType -> {
                addImportFor("java.math.BigDecimal")
                "BigDecimal.valueOf(${bound}L)"
            }
            else -> throw IllegalStateException(
                "Entity validator for ${this.entityDef.entityBaseName}: Min/Max constraint on field '${field.classFieldName}' of type ${field.fieldType} is not supported yet."
            )
        }

    }


}

package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.ConditionalPresenceKind
import org.maiaframework.gen.spec.definition.ConditionalPresenceRuleDef
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.SharedReferenceRuleDef
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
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

        this.entityDef.sharedReferenceRuleDefs.forEach { rule ->
            addConstructorArg(ClassFieldDef.aClassField(entityDef.sharedReferenceLookupFieldName(rule), entityDef.sharedReferenceLookupClassDef(rule).fqcn).privat().build())
        }

    }


    override fun renderFunctions() {

        addImportFor("org.maiaframework.common.entityvalidation.ConstraintKind")
        addImportFor("org.maiaframework.common.entityvalidation.ValidationResult")
        addImportFor("org.maiaframework.common.entityvalidation.Violations")
        addImportFor(this.entityDef.entityFqcn)

        val entityUqcn = this.entityDef.entityUqcn

        blankLine()
        blankLine()
        appendLine("    fun validate(entity: $entityUqcn): ValidationResult {")
        blankLine()
        appendLine("        val violations = Violations()")

        this.entityDef.allEntityFieldsSorted.forEach { renderFieldChecks(it) }

        this.entityDef.conditionalPresenceRuleDefs.forEach { renderConditionalPresenceCheck(it) }

        this.entityDef.sharedReferenceRuleDefs.forEach { renderSharedReferenceCheck(it) }

        this.entityDef.validatorUniqueIndexDefs.filter { it.isMultiField }.forEach { renderMultiFieldUniqueCheck(it) }

        blankLine()
        appendLine("        return violations.toResult()")
        blankLine()
        appendLine("    }")

    }


    /**
     * A Conditional presence rule is about one field's presence given another's value, so it is a field-level
     * Violation on the dependent field, with the other field and the values as parameters. A null enum field
     * counts as not being one of the values.
     */
    private fun renderConditionalPresenceCheck(rule: ConditionalPresenceRuleDef) {

        val dependent = rule.dependentFieldDef
        val whenField = rule.whenFieldDef
        val dependentName = dependent.classFieldName.value
        val whenName = whenField.classFieldName.value
        val valueList = rule.values.joinToString(", ") { "\"$it\"" }
        val whenExpression = if (whenField.nullable) "entity.$whenName?.name" else "entity.$whenName.name"
        val parameters = "mapOf(\"whenField\" to \"$whenName\", \"values\" to listOf($valueList))"
        val message = "${`escaped label of`(dependent)} ${rule.kind.messagePhrase} ${`escaped label of`(whenField)} is ${rule.values.joinToString(" or ")}"

        // Required unless: absent while the other field is not one of the values. Forbidden when: present while it is.
        val (presenceTest, membershipTest) = when (rule.kind) {
            ConditionalPresenceKind.REQUIRED_UNLESS -> "== null" to "!in"
            ConditionalPresenceKind.FORBIDDEN_WHEN -> "!= null" to "in"
        }

        blankLine()
        appendLine("        if (entity.$dependentName $presenceTest && $whenExpression $membershipTest listOf($valueList)) { violations.add(ConstraintKind.${rule.kind.name}, \"$dependentName\", $parameters, \"$message\") }")

    }


    /**
     * A Shared reference rule is a field-level Violation on the reference to the record that disagrees. A referenced
     * record that does not exist is reported by the foreign key check alone: the lookup answers null when it is the
     * disagreeing one, and the shared one is confirmed to exist before the rule is reported as broken.
     */
    private fun renderSharedReferenceCheck(rule: SharedReferenceRuleDef) {

        val field = rule.fieldDef
        val sharedField = rule.sharedFieldDef
        val name = field.classFieldName.value
        val sharedName = sharedField.classFieldName.value
        val lookup = this.entityDef.sharedReferenceLookupFieldName(rule)
        val existsLookup = this.entityDef.foreignKeyExistsLookupFieldName(sharedField)
        val message = "${`escaped label of`(field)} must have the same ${`escaped label of`(sharedField)}"

        fun safeCall(field: EntityFieldDef) = if (field.nullable) "?." else "."

        blankLine()
        appendLine("        entity.$name${safeCall(field)}let { value ->")
        appendLine("            entity.$sharedName${safeCall(sharedField)}let { shared ->")
        appendLine("                val sharedOfValue = this.$lookup.${rule.lookupFunctionName}(value)")
        appendLine("                if (sharedOfValue != null && sharedOfValue != shared && this.$existsLookup.${sharedName}Exists(shared)) { violations.add(ConstraintKind.SAME_REFERENCE, \"$name\", mapOf(\"sharedField\" to \"$sharedName\"), \"$message\") }")
        appendLine("            }")
        appendLine("        }")

    }


    /**
     * A clash on a multi-field unique Database Index is about the combination, so it is an object-level Violation: no
     * field, the field names as parameters. A nullable member that is null skips the check, as the database treats nulls
     * in a unique Database Index as distinct, unless the Database Index treats them as equal.
     */
    private fun renderMultiFieldUniqueCheck(index: DatabaseIndexDef) {

        val fields = index.indexDef.entityFieldDefs
        val lookup = this.entityDef.uniqueLookupFieldName(index)
        val primaryKey = `primary key argument`()
        val names = fields.map { it.classFieldName.value }
        val labels = fields.map { `escaped label of`(it) }
        val nullChecks = fields.filter { it.nullable && !index.indexDef.nullsEqual }.map { "${it.classFieldName} != null" }
        val arguments = names.joinToString(", ") { "entity.$it" }
        val takenTest = "this.$lookup.${this.entityDef.uniqueLookupFunctionName(index)}($arguments, $primaryKey)"
        val test = (nullChecks.map { "entity.${it}" } + takenTest).joinToString(" && ")
        val parameters = "mapOf(\"fields\" to listOf(${names.joinToString(", ") { "\"$it\"" }}))"
        val message = "${labels.joinToString(" and ")} combination is already in use"

        blankLine()
        appendLine("        if ($test) { violations.add(ConstraintKind.UNIQUE, null, $parameters, \"$message\") }")

    }


    private fun renderFieldChecks(field: EntityFieldDef) {

        val constraints = field.classFieldDef.validationConstraints
        val nullable = field.nullable
        val checks = mutableListOf<String>()
        val name = field.classFieldName.value
        val label = `escaped label of`(field)

        fun violation(kind: String, parameters: String, message: String) =
            "violations.add(ConstraintKind.$kind, \"$name\", $parameters, \"$label $message\")"

        // A string microtype or value class is checked through its underlying string, bound as `text` below.
        val isWrappedText = `is wrapped string`(field)
        val isText = isTextLike(field)
        val text = if (isWrappedText) "text" else "value"

        fun requireText(kind: String) {
            check(isText) {
                "Entity validator for ${this.entityDef.entityBaseName}: $kind constraint on field '$name' of type ${field.fieldType} is not supported yet; only plain string fields are."
            }
        }

        if (nullable && constraints.any { it is NotNullConstraintDef }) {
            checks.add("if (value == null) { ${violation("NOT_NULL", "emptyMap()", "must not be null")} }")
        }

        // Non-null strings get an implicit NotBlank. An explicit NotEmpty overrides it, otherwise "" would
        // be reported twice and whitespace-only text would be rejected despite the spec only asking for non-empty.
        val hasNotEmpty = constraints.any { it is NotEmptyConstraintDef }

        if (constraints.any { it is NotBlankConstraintDef } && !hasNotEmpty && isTextLike(field)) {
            requireText("NotBlank")
            val test = if (nullable) "$text == null || $text.isBlank()" else "$text.isBlank()"
            checks.add("if ($test) { ${violation("NOT_BLANK", "emptyMap()", "must not be blank")} }")
        }

        if (hasNotEmpty) {
            requireText("NotEmpty")
            val test = if (nullable) "$text == null || $text.isEmpty()" else "$text.isEmpty()"
            checks.add("if ($test) { ${violation("NOT_EMPTY", "emptyMap()", "must not be empty")} }")
        }

        constraints.filterIsInstance<LengthConstraintDef>().firstOrNull()?.takeIf { isTextLike(field) }?.let { length ->
            requireText("Length")
            val min = length.min
            val max = length.max
            val bounds = listOfNotNull(min?.let { "$text.length < ${it}L" }, max?.let { "$text.length > ${it}L" }).joinToString(" || ")
            if (bounds.isNotEmpty()) {
                val parameters = "mapOf(" + listOfNotNull(min?.let { "\"min\" to ${it}L" }, max?.let { "\"max\" to ${it}L" }).joinToString(", ") + ")"
                val message = when {
                    min != null && max != null -> "length must be between $min and $max"
                    min != null -> "length must be at least $min"
                    else -> "length must be at most $max"
                }
                val test = `guard against null`(nullable, text, bounds, parenthesised = true)
                checks.add("if ($test) { ${violation("LENGTH", parameters, message)} }")
            }
        }

        constraints.filterIsInstance<MinConstraintDef>().firstOrNull()?.let { min ->
            val bound = numericLiteral(field, min.minValue)
            val test = `guard against null`(nullable, "value", "value < $bound")
            checks.add("if ($test) { ${violation("MIN", "mapOf(\"value\" to ${min.minValue}L)", "must be at least ${min.minValue}")} }")
        }

        constraints.filterIsInstance<MaxConstraintDef>().firstOrNull()?.let { max ->
            val bound = numericLiteral(field, max.maxValue)
            val test = `guard against null`(nullable, "value", "value > $bound")
            checks.add("if ($test) { ${violation("MAX", "mapOf(\"value\" to ${max.maxValue}L)", "must be at most ${max.maxValue}")} }")
        }

        if (constraints.any { it is EmailConstraintDef }) {
            requireText("Email")
            addImportFor("org.maiaframework.common.entityvalidation.isValidEmail")
            checks.add("if (!isValidEmail($text)) { ${violation("EMAIL", "emptyMap()", "must be a valid email address")} }")
        }

        if (constraints.any { it is UrlConstraintDef }) {
            requireText("Url")
            addImportFor("org.maiaframework.common.entityvalidation.isValidUrl")
            checks.add("if (!isValidUrl($text)) { ${violation("URL", "emptyMap()", "must be a valid URL")} }")
        }

        // A field with a plain and a lowercased Database Index is reported once, whichever of them it clashes on.
        val uniqueIndexes = this.entityDef.validatorUniqueIndexDefs.filter { !it.isMultiField && it.indexDef.classFieldDefs.single().classFieldName == field.classFieldName }

        if (uniqueIndexes.isNotEmpty()) {
            // Null can clash only on a Database Index that treats nulls as equal, so only the others are guarded.
            val (nullsEqualIndexes, otherIndexes) = uniqueIndexes.partition { it.indexDef.nullsEqual }
            val takenTests = { indexes: List<DatabaseIndexDef> ->
                indexes.joinToString(" || ") { index ->
                    "this.${this.entityDef.uniqueLookupFieldName(index)}.${this.entityDef.uniqueLookupFunctionName(index)}(value, ${`primary key argument`()})"
                }
            }
            val guardedTest = otherIndexes.ifEmpty { null }
                ?.let { `guard against null`(nullable, "value", takenTests(it), parenthesised = it.size > 1) }
            val test = when {
                guardedTest == null -> takenTests(nullsEqualIndexes)
                nullsEqualIndexes.isEmpty() -> guardedTest
                else -> "${takenTests(nullsEqualIndexes)} || ($guardedTest)"
            }
            checks.add("if ($test) { ${violation("UNIQUE", "emptyMap()", "is already in use")} }")
        }

        if (field in this.entityDef.validatorForeignKeyFieldDefs) {
            val lookup = this.entityDef.foreignKeyExistsLookupFieldName(field)
            val test = `guard against null`(nullable, "value", "!this.$lookup.${field.classFieldName}Exists(value)")
            checks.add("if ($test) { ${violation("FOREIGN_KEY", "emptyMap()", "must reference an existing record")} }")
        }

        if (checks.isNotEmpty()) {
            blankLine()
            appendLine("        entity.$name.let { value ->")
            if (isWrappedText && constraints.any { it is NotBlankConstraintDef || it is NotEmptyConstraintDef || it is LengthConstraintDef || it is EmailConstraintDef || it is UrlConstraintDef }) {
                appendLine("            val text = value${if (nullable) "?" else ""}.value")
            }
            checks.forEach { appendLine("            $it") }
            appendLine("        }")
        }

    }


    /** A string microtype or value class: checked through its underlying string rather than the field itself. */
    private fun `is wrapped string`(field: EntityFieldDef): Boolean {

        return field.fieldType is StringTypeFieldType || field.fieldType is StringValueClassFieldType

    }


    /** Text constraints only make sense on string-valued fields; enum, period, uuid and similar are skipped. */
    private fun isTextLike(field: EntityFieldDef): Boolean {

        return field.fieldType is StringFieldType || field.fieldType is UrlFieldType || `is wrapped string`(field)

    }


    /** The field's display name (or its name), escaped so it can sit inside a generated Kotlin string literal. */
    private fun `escaped label of`(field: EntityFieldDef): String {

        return (field.classFieldDef.displayName?.value ?: field.classFieldName.value)
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")

    }


    /** The expression naming the Entity's primary key, whether it is a single field or a composite. */
    private fun `primary key argument`(): String {

        return if (this.entityDef.hasCompositePrimaryKey) {
            "entity.primaryKey"
        } else {
            "entity.${this.entityDef.primaryKeyClassFields.single().classFieldName}"
        }

    }


    /** Prefixes [test] with a null check on [variable] when the field is nullable, so a null value passes. */
    private fun `guard against null`(nullable: Boolean, variable: String, test: String, parenthesised: Boolean = false): String {

        return when {
            !nullable -> test
            parenthesised -> "$variable != null && ($test)"
            else -> "$variable != null && $test"
        }

    }


    private fun numericLiteral(field: EntityFieldDef, bound: Long): String {

        return when (field.fieldType) {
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

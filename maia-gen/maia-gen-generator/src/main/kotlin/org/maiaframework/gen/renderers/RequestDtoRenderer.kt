package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.AnnotationDefs
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.RequestDtoDef
import org.maiaframework.gen.spec.definition.lang.AnnotationUsageSite
import org.maiaframework.gen.spec.definition.lang.BooleanFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanTypeFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ConstructorArg
import org.maiaframework.gen.spec.definition.lang.DataClassFieldType
import org.maiaframework.gen.spec.definition.lang.UuidFieldType
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.EsDocFieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.FieldTypes.isStringBased
import org.maiaframework.gen.spec.definition.lang.FieldTypes.isValueFieldWrapper
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.lang.FqcnFieldType
import org.maiaframework.gen.spec.definition.lang.JoinFetchDtoFieldType
import org.maiaframework.gen.spec.definition.lang.EntityRefFieldType
import org.maiaframework.gen.spec.definition.lang.InstantFieldType
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.IntTypeFieldType
import org.maiaframework.gen.spec.definition.lang.IntValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.ListFieldType
import org.maiaframework.gen.spec.definition.lang.LocalDateFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
import org.maiaframework.gen.spec.definition.lang.LongTypeFieldType
import org.maiaframework.gen.spec.definition.lang.MapFieldType
import org.maiaframework.gen.spec.definition.lang.ObjectIdFieldType
import org.maiaframework.gen.spec.definition.lang.PeriodFieldType
import org.maiaframework.gen.spec.definition.lang.RequestDtoFieldType
import org.maiaframework.gen.spec.definition.lang.SetFieldType
import org.maiaframework.gen.spec.definition.lang.SimpleResponseDtoFieldType
import org.maiaframework.gen.spec.definition.lang.StringFieldType
import org.maiaframework.gen.spec.definition.lang.StringTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.UrlFieldType


class RequestDtoRenderer(
    private val requestDtoDef: RequestDtoDef
) : AbstractKotlinRenderer(
    requestDtoDef.classDef
) {


    init {

        this.requestDtoDef.classFieldDefs.forEach { classField ->

            val annotations = if (!this.requestDtoDef.useJakartaValueConstraints) {
                // Entity validator in charge: keep only the presence check that protects the `_raw!!` accessors
                if (classField.nullable) emptyList() else listOf(AnnotationDefs.VALIDATION_CONSTRAINT_NOT_NULL)
            } else if (classField.fieldType.isStringBased()) {
                classField.validationAnnotations
            } else {
                classField.validationAnnotations.filter { it.fqcn != Fqcns.VALIDATOR_CONSTRAINT_LENGTH }
            }

            addConstructorArg(ConstructorArg(classField, annotations))
            addImportFor(classField.fieldType)

        }

    }


    override fun renderSingleArgConstructor(constructorArg: ConstructorArg) {

        renderMultipleConstructorArgs(listOf(constructorArg))

    }


    override fun renderMultipleConstructorArgs(args: List<ConstructorArg>) {

        val argCount = args.size

        appendLine("(")

        args.forEachIndexed { index, constructorArg ->

            val commaOrNot = if (index + 1 == argCount) "" else ","
            val classField = constructorArg.classFieldDef
            val fieldIsNullable = classField.nullable
            val fieldRequiresJsonPropertyAnnotation = doesFieldRequireJsonPropertyAnnotation(classField)

            if (fieldRequiresJsonPropertyAnnotation) {
                addImportFor(Fqcns.JACKSON_JSON_PROPERTY)
            }

            val fieldName = classField.classFieldName
            val isEnum = classField.fieldType is EnumFieldType
            val isUrl = classField.fieldType is UrlFieldType
            val isValueFieldWrapper = classField.fieldType.isValueFieldWrapper()

            val usageSite = if (isEnum || isUrl) {
                null
            } else {
                AnnotationUsageSite.field
            }

            constructorArg.annotationDefs.forEach { appendLine("    ${it.toStringInKotlin(usageSite)}") }

            if (fieldRequiresJsonPropertyAnnotation) {
                appendLine("    @param:JsonProperty(\"$fieldName\", access = JsonProperty.Access.READ_WRITE) ")
            }

            val isPeriod = classField.fieldType is PeriodFieldType
            val isNullableList = fieldIsNullable && classField.fieldType is ListFieldType
            val visibility = if ((fieldIsNullable && !isPeriod) && !isNullableList) "" else "private "

            val variableType = if (isEnum || isValueFieldWrapper) {
                if (fieldIsNullable) {
                    ""
                } else {
                    "val "
                }
            } else {
                "val "
            }

            val constructorArgName =
                if (fieldIsNullable == false || isUrl || isPeriod || isNullableList) "${fieldName}_raw" else fieldName
            val unwrappedFieldType =
                if (isPeriod) classField.copy(fieldType = FieldTypes.string) else classField.unWrapIfComplexType()
            addImportFor(unwrappedFieldType.fieldType)

            appendLine("    $visibility$variableType$constructorArgName: ${unwrappedFieldType.convertToNullable().unqualifiedToString}$commaOrNot")

        }

        append(")")

    }


    private fun doesFieldRequireJsonPropertyAnnotation(classField: ClassFieldDef): Boolean {

        return true

    }


    override fun renderFunctions() {

        renderGetters()
        renderFunction_toString()

    }


    private fun renderGetters() {

        this.requestDtoDef.dtoFieldDefs.map { it.classFieldDef }.forEach { field ->

            val fieldType = field.fieldType

            when (fieldType) {
                is BooleanFieldType -> renderGetterIfNonNullableField(field)
                is BooleanTypeFieldType -> renderGetterForValueWrapper(field)
                is BooleanValueClassFieldType -> renderGetterForValueWrapper(field)
                is DataClassFieldType -> TODO()
                is DoubleFieldType -> renderGetterIfNonNullableField(field)
                is EnumFieldType -> renderGetterForEnum(field)
                is EsDocFieldType -> renderGetterIfNonNullableField(field)
                is ForeignKeyFieldType -> renderGetterIfNonNullableField(field)
                is FqcnFieldType -> renderGetterIfNonNullableField(field)
                is JoinFetchDtoFieldType -> TODO("YAGNI?")
                is EntityRefFieldType -> renderGetterIfNonNullableField(field)
                is InstantFieldType -> renderGetterIfNonNullableField(field)
                is IntFieldType -> renderGetterIfNonNullableField(field)
                is BigDecimalFieldType -> renderGetterIfNonNullableField(field)
                is IntTypeFieldType -> renderGetterForValueWrapper(field)
                is IntValueClassFieldType -> renderGetterForValueWrapper(field)
                is ListFieldType -> if (field.nullable) renderGetterForNullableList(field) else renderGetterIfNonNullableField(field)
                is LocalDateFieldType -> renderGetterIfNonNullableField(field)
                is LongFieldType -> renderGetterIfNonNullableField(field)
                is LongTypeFieldType -> renderGetterForValueWrapper(field)
                is MapFieldType -> renderGetterIfNonNullableField(field)
                is ObjectIdFieldType -> renderGetterIfNonNullableField(field)
                is PeriodFieldType -> renderGetterForPeriod(field)
                is RequestDtoFieldType -> renderGetterIfNonNullableField(field)
                is SetFieldType -> renderGetterIfNonNullableField(field)
                is SimpleResponseDtoFieldType -> renderGetterIfNonNullableField(field)
                is StringFieldType -> renderGetterIfNonNullableField(field)
                is StringTypeFieldType -> renderGetterForValueWrapper(field)
                is StringValueClassFieldType -> renderGetterForValueWrapper(field)
                is UrlFieldType -> renderGetterForUrl(field)
                is UuidFieldType -> renderGetterIfNonNullableField(field)
            }

        }

    }


    private fun renderGetterForValueWrapper(fieldDef: ClassFieldDef) {

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        blankLine()
        blankLine()
        appendLine("    @get:JsonIgnore")

        if (fieldDef.nullable) {
            appendLine("    val ${fieldDef.classFieldName} = ${fieldDef.classFieldName}?.let { ${fieldDef.fieldType.unqualifiedToString}(it) }")
        } else {
            appendLine("    val ${fieldDef.classFieldName}")
            appendLine("        get() = ${fieldDef.fieldType.uqcn}(${fieldDef.classFieldName}_raw!!)")
        }

    }


    private fun renderGetterForUrl(fieldDef: ClassFieldDef) {

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        blankLine()
        blankLine()
        appendLine("    @get:JsonIgnore")
        appendLine("    val ${fieldDef.classFieldName}")

        if (fieldDef.nullable) {
            appendLine("        get() = ${fieldDef.classFieldName}_raw?.let { ${fieldDef.fieldType.unqualifiedToString}(it) }")
        } else {
            appendLine("        get() = ${fieldDef.fieldType.uqcn}(${fieldDef.classFieldName}_raw!!)")
        }

    }


    private fun renderGetterForEnum(fieldDef: ClassFieldDef) {

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        blankLine()
        blankLine()
        appendLine("    @get:JsonIgnore")

        if (fieldDef.nullable) {
            appendLine("    val ${fieldDef.classFieldName} = ${fieldDef.classFieldName}?.let { ${fieldDef.fieldType.unqualifiedToString}.valueOf(it) }")
        } else {
            appendLine("    val ${fieldDef.classFieldName}")
            appendLine("        get() = ${fieldDef.unqualifiedToString}.valueOf(${fieldDef.classFieldName}_raw!!)")
        }

    }


    private fun renderGetterForPeriod(fieldDef: ClassFieldDef) {

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        blankLine()
        blankLine()
        appendLine("    @get:JsonIgnore")
        appendLine("    val ${fieldDef.classFieldName}")

        if (fieldDef.nullable) {
            appendLine("        get() = ${fieldDef.classFieldName}_raw?.let { Period.parse(it) }")
        } else {
            appendLine("        get() = ${fieldDef.classFieldName}_raw!!.let { Period.parse(it) }")
        }

    }


    private fun renderFunction_toString() {

        blankLine()
        blankLine()
        appendLine("    override fun toString(): String {")
        blankLine()
        appendLine("        return \"${this.requestDtoDef.uqcn}{\" +")
        append("                ")

        val lines: String = this.requestDtoDef.classFieldDefs
            .map { fd ->

                if (fd.isMasked) {
                    "\"${fd.classFieldName} = 'MASKED'\" +"
                } else {
                    "\"${fd.classFieldName} = '\" + this.${fd.classFieldName} + '\\'' +"
                }

            }.joinToString(" \", \" + \n                ")

        append(lines)

        appendLine("\n                \"}\"")
        blankLine()
        appendLine("    }")

    }


    private fun renderGetterForNullableList(fieldDef: ClassFieldDef) {

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        append("""
            |
            |
            |    @get:JsonIgnore
            |    val ${fieldDef.classFieldName}: ${fieldDef.fieldType.unqualifiedToString} by lazy { ${fieldDef.classFieldName}_raw ?: emptyList() }
            |""".trimMargin())

    }


    private fun renderGetterIfNonNullableField(fieldDef: ClassFieldDef) {

        if (fieldDef.nullable) {
            return
        }

        addImportFor(Fqcns.JACKSON_JSON_IGNORE)

        append("""
            |
            |
            |    @get:JsonIgnore
            |    val ${fieldDef.classFieldName}: ${fieldDef.unqualifiedToString} by lazy { ${fieldDef.classFieldName}_raw!! }
            |""".trimMargin())

    }


}

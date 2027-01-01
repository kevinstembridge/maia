package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.AngularComponentNames
import org.maiaframework.gen.spec.definition.AngularFormDef
import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.ConditionalPresenceKind
import org.maiaframework.gen.spec.definition.ConditionalPresenceRuleDef
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.TypescriptImports
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.validation.EmailConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotBlankConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotNullConstraintDef
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.validation.PeriodConstraintDef
import org.maiaframework.gen.spec.definition.validation.UrlConstraintDef


class AngularSignalFormComponentRenderer(
    private val angularFormDef: AngularFormDef,
    angularComponentNames: AngularComponentNames,
    providerServices: List<String>,
    private val chipFields: List<ManyToManyChipFieldDef> = emptyList(),
    private val timestampedFields: List<ManyToManyTimestampedFieldDef> = emptyList()
) : AbstractAngularComponentRenderer(
    angularComponentNames,
    providerServices
) {


    override val hostClasses = StylingContract.hostClassesOfForm(angularFormDef.inlineFormOrDialog)


    private val requestDtoFieldNames = this.angularFormDef.requestDtoDef.dtoFieldDefs.map { it.classFieldDef.classFieldName }.toSet()


    /** The form model holds only the fields of the request DTO. Read-only fields are displayed from the fetched DTO. */
    private val modelFields = this.angularFormDef.formModelFields.filter { it.classFieldDef.classFieldName in requestDtoFieldNames }


    private val numberFields = modelFields.filter { it.isNumberInput }


    private val typeaheadFields = modelFields.filter { it.isTypeahead }


    private val clearableSelectFields = modelFields.filter { it.selectOptionsDef != null && it.classFieldDef.nullable }


    private val localDateFields = modelFields.filter { it.isLocalDate }


    private val freeListFields = modelFields.filter { it.isFreeList }


    private val linkedFields = modelFields.filter { it.linksToAField }


    private val withFetchForEdit = this.angularFormDef.fetchForEditDtoDef != null


    private val modelFieldNames = modelFields.map { it.fieldName.value }.toSet()


    private val fetchedDtoFieldNames = this.angularFormDef.fetchForEditDtoDef?.dtoDef?.allFields?.map { it.classFieldName.value }?.toSet() ?: emptySet()


    /**
     * The Conditional presence rules the form enforces: those whose dependent field is in the form model and whose
     * controlling field is in the form model or the fetched DTO. Any other rule is left to the server.
     */
    private val presenceRules: List<ConditionalPresenceRuleDef> = this.angularFormDef.conditionalPresenceRuleDefs.filter { rule ->
        rule.dependentFieldName in modelFieldNames
            && (rule.whenFieldName in modelFieldNames || rule.whenFieldName in fetchedDtoFieldNames)
    }


    init {

        addImport("@angular/core", "Component")
        addImport("@angular/core", "inject")
        addImport("@angular/core", "output")
        addImport("@angular/core", "signal")

        if (withFetchForEdit) {
            addImport("@angular/core", "OnInit")
        }

        if (angularFormDef.formPurpose == FormPurpose.edit || angularFormDef.isEntityCreateForm) {
            addImport("@angular/core", "input")
        }

        if (linkedFields.isNotEmpty()) {
            addImport("@angular/core", "computed")
        }

        addImport("@angular/forms/signals", "form")
        addImport("@angular/forms/signals", "FormField", isModule = true)
        addImport("@angular/forms/signals", "submit")
        addImport("rxjs", "firstValueFrom")

        if (this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG) {
            addImport("@angular/material/dialog", "MatDialog")
            addImport("@angular/material/dialog", "MatDialogRef")
            addImport("@angular/material/dialog", "MatDialogTitle", isModule = true)
            addImport("@angular/material/dialog", "MatDialogContent", isModule = true)
            addImport("@angular/material/dialog", "MatDialogActions", isModule = true)
        }

        if (angularFormDef.context != null) {
            addImport("@angular/material/dialog", "MAT_DIALOG_DATA")
        }

        this.angularFormDef.onSuccessUrl?.let {
            addImport("@angular/router", "Router")
        }

        this.angularFormDef.fetchForEditDtoDef?.let { fetchForEditDtoDef ->
            addImport(fetchForEditDtoDef.typescriptImport)
        }

        if (angularFormDef.formPurpose == FormPurpose.create && angularFormDef.isEntityCreateForm) {
            val createdEntityDef = this.angularFormDef.createdEntityDef
            if (createdEntityDef != null && createdEntityDef.createReturnsEntityRef) {
                addImport(createdEntityDef.entityRefDef.refDtoTypescriptImport)
            } else {
                addImport("@maia/maia-ui", "EntityCreatedResponseDto")
            }
        }

        addImport(this.angularFormDef.formServiceTypescriptImport)
        this.angularFormDef.context?.let { addImport(it.typescriptImport) }
        addImport(this.angularFormDef.requestDtoDef.typescriptImport)
        addImport("@angular/material/button", "MatButtonModule", isModule = true)
        addImport("@angular/material/input", "MatInputModule", isModule = true)
        addImport("@angular/material/form-field", "MatFormFieldModule", isModule = true)

        if (this.angularFormDef.htmlFormFields.any { it.htmlInputType == HtmlInputType.password }) {
            addImport("@angular/material/icon", "MatIconModule", isModule = true)
        }

        if (angularFormDef.readOnlyFormFields.any { it.isUuid && it.fieldType !is ForeignKeyFieldType }) {
            addImport("@maia/maia-ui", "ShortId", isModule = true)
        }

        addImport(TypescriptImports.problemDetail)

        this.angularFormDef.allTypeaheadDefs.forEach { typeaheadDef ->
            addImport(typeaheadDef.typescriptComponentImport)
        }

        modelFields.mapNotNull { it.selectOptionsDef }.forEach {
            addImport(it.angularComponentTypescriptImport)
        }

        if (freeListFields.isNotEmpty()) {
            addImport("@angular/material/chips", "MatChipsModule", isModule = true)
            addImport("@angular/material/chips", "MatChipInputEvent")
            addImport("@angular/material/icon", "MatIconModule", isModule = true)
        }

        chipFields.forEach { chip ->
            addImport(chip.typeaheadDef.typescriptComponentImport)
            addImport(chip.esDocImport)
        }

        if (timestampedFields.isNotEmpty()) {

            addImport("@angular/material/icon", "MatIconModule", isModule = true)
            addImport("@angular/material/datepicker", "MatDatepicker", isModule = true)
            addImport("@angular/material/datepicker", "MatDatepickerInput", isModule = true)
            addImport("@angular/material/datepicker", "MatDatepickerToggle", isModule = true)
            addImport("@angular/material/timepicker", "MatTimepicker", isModule = true)
            addImport("@angular/material/timepicker", "MatTimepickerInput", isModule = true)
            addImport("@angular/material/timepicker", "MatTimepickerToggle", isModule = true)

            timestampedFields.forEach { field ->
                addImport(field.typeaheadDef.typescriptComponentImport)
                addImport(field.esDocImport)
            }

        }

        if (this.angularFormDef.hasAnyBooleanFields) {
            addImport("@angular/material/checkbox", "MatCheckbox", isModule = true)
        }

        if (this.angularFormDef.hasAnyInstantFields || localDateFields.isNotEmpty()) {
            addImport("@angular/material/datepicker", "MatDatepicker", isModule = true)
            addImport("@angular/material/datepicker", "MatDatepickerInput", isModule = true)
            addImport("@angular/material/datepicker", "MatDatepickerToggle", isModule = true)
        }

        if (this.angularFormDef.hasAnyInstantFields) {
            addImport("@angular/material/timepicker", "MatTimepicker", isModule = true)
            addImport("@angular/material/timepicker", "MatTimepickerInput", isModule = true)
            addImport("@angular/material/timepicker", "MatTimepickerToggle", isModule = true)
        }

        if (this.angularFormDef.htmlFormFields.any { it.stringValueClassListEnumOptionsDef != null }) {
            addImport("@angular/material/select", "MatSelect", isModule = true)
            addImport("@angular/material/select", "MatOption", isModule = true)
            addImport("@angular/material/tooltip", "MatTooltip", isModule = true)
        }

        this.angularFormDef.htmlFormFields.mapNotNull { it.stringValueClassListEnumOptionsDef }.forEach {
            addImport(it.selectOptionsTypescriptImport)
        }

        if (this.angularFormDef.hasAnyMatSelectFields) {

            addImport("@angular/material/select", "MatOption", isModule = true)
            addImport("@angular/material/select", "MatSelect", isModule = true)
            addImport("@angular/material/tooltip", "MatTooltip", isModule = true)

            this.angularFormDef.enumsForMatSelectFields.forEach { enumDef ->
                addImport(enumDef.typescriptImport)
                addImport(enumDef.selectOptionsTypescriptImport)
            }

        }

    }


    override fun renderComponentSource() {

        val implementsOnInit = if (withFetchForEdit) " implements OnInit" else ""

        appendLine("export class $className$implementsOnInit {")

        `render class fields`()
        `render function ngOnInit`()
        `render free list methods`()
        `render chip entity methods`()
        `render timestamped join methods`()
        `render function onSubmit`()
        `render function onCancel`()

        blankLine()
        blankLine()
        appendLine("}")

    }


    private fun `render class fields`() {

        `render class field entityId`()
        `render class fields for outputs`()
        `render class field formService`()
        `render class fields for async validation services`()
        `render class field problemDetail`()
        `render class fields for enum MatSelect fields`()
        `render class fields for string value class list options`()
        `render class fields for password visibility toggle`()
        `render class field dialogFormModel`()
        `render class field dialogForm`()
        `render class field loading`()
        `render class fields for chip fields`()
        `render class fields for timestamped fields`()
        `render class fields for linked fields`()
        `render class field dialogRef`()
        `render class field context`()
        `render class field router`()

    }


    private fun `render class field entityId`() {

        if (angularFormDef.formPurpose == FormPurpose.edit) {

            append("""
                |
                |
                |    entityId = input.required<${angularFormDef.entityIdInjectType}>();
                |""".trimMargin()
            )

        }

    }


    private fun `render class fields for outputs`() {

        if (this.angularFormDef.delegateFormSubmission.value) {

            append("""
                |
                |
                |    readonly onFormSubmission = output<${this.angularFormDef.requestDtoDef.uqcn}>();
                |""".trimMargin()
            )

        }

        if (this.angularFormDef.isEntityCreateForm) {

            append("""
                |
                |
                |    readonly onSuccess = output<${this.angularFormDef.createResponseTypeName}>();
                |
                |
                |    /** Set to false when embedding the form to stay on the current page after a successful create. */
                |    readonly navigateOnSuccess = input(true);
                |""".trimMargin()
            )

        } else if (this.angularFormDef.emitEventOnSuccess.value) {

            append("""
                |
                |
                |    readonly onSuccess = output();
                |""".trimMargin()
            )

        }

        if (this.angularFormDef.emitEventOnError.value) {

            append("""
                |
                |
                |    readonly onErrorEvent = output<any>();
                |""".trimMargin()
            )

        }

        if (this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.INLINE_FORM) {

            append("""
                |
                |
                |    onCancel = output();
                |""".trimMargin()
            )

        }

    }


    private fun `render class field formService`() {

        append("""
            |
            |
            |    private readonly formService = inject(${this.angularFormDef.formServiceClassName});
            |""".trimMargin()
        )

    }


    /**
     * The exists-by function belongs to the service of the entity that owns the unique index, which is not
     * necessarily the form's own service.
     */
    private fun `render class fields for async validation services`() {

        modelFields
            .mapNotNull { it.asyncValidatorDef }
            .distinctBy { it.apiServiceFieldName }
            .forEach { asyncValidatorDef ->

                append("""
                    |
                    |
                    |    private readonly ${asyncValidatorDef.apiServiceFieldName} = inject(${asyncValidatorDef.apiServiceName});
                    |""".trimMargin()
                )

            }

    }


    private fun `render class field problemDetail`() {

        append("""
            |
            |
            |    problemDetail = signal<ProblemDetail | null>(null);
            |""".trimMargin()
        )

    }


    private fun `render class fields for enum MatSelect fields`() {

        this.angularFormDef.enumsForMatSelectFields
            .filter { it.withEnumSelectionOptions }
            .distinctBy { it.selectOptionsUqcn }
            .forEach { enumDef ->

            append("""
                |
                |
                |    protected readonly ${enumDef.selectOptionsUqcn} = ${enumDef.selectOptionsUqcn};
                |""".trimMargin())

        }

    }


    private fun `render class fields for string value class list options`() {

        this.angularFormDef.htmlFormFields
            .mapNotNull { it.stringValueClassListEnumOptionsDef }
            .distinctBy { it.selectOptionsUqcn }
            .forEach { enumOptionsDef ->

            append("""
                |
                |
                |    protected readonly ${enumOptionsDef.selectOptionsUqcn} = ${enumOptionsDef.selectOptionsUqcn};
                |""".trimMargin())

        }

    }


    private fun `render class fields for password visibility toggle`() {

        this.angularFormDef.htmlFormFields
            .filter { it.htmlInputType == HtmlInputType.password }
            .forEach { field ->

            append("""
                |
                |
                |    ${field.fieldName}PasswordVisible = signal(false);
                |""".trimMargin())

        }

    }


    private val modelTypeName: String
        get() {

            val requiredDtoType = "Required<${this.angularFormDef.requestDtoDef.uqcn}>"

            // The request DTO may have fields that are not part of the form, e.g. many-to-many associations
            val dtoType = if (modelFields.size == requestDtoFieldNames.size) {
                requiredDtoType
            } else {
                "Pick<$requiredDtoType, ${modelFields.joinToString(" | ") { "'${it.fieldName}'" }}>"
            }

            // A typeahead holds the selected document (or the text being typed) until it is mapped to its id on submit.
            val overrides = numberFields.map { "${it.fieldName}: number | null" } +
                typeaheadFields.map { "${it.fieldName}: any" } +
                clearableSelectFields.map { "${it.fieldName}: string | null" }

            if (overrides.isEmpty()) {
                return dtoType
            }

            val omitted = (numberFields + typeaheadFields + clearableSelectFields).joinToString(" | ") { "'${it.fieldName}'" }

            return "Omit<$dtoType, $omitted> & { ${overrides.joinToString("; ")} }"

        }


    private fun `render class field dialogFormModel`() {

        append("""
            |
            |
            |    dialogFormModel = signal<$modelTypeName>({
            |""".trimMargin()
        )

        modelFields.sortedBy { it.fieldName }.forEach { fieldDef ->

            append(
                """
                    |        ${fieldDef.fieldName}: ${fieldDef.initialFormValue},
                    |""".trimMargin()
            )

        }

        append("""
            |    });
            |""".trimMargin()
        )

    }


    private fun `render class field dialogForm`() {

        blankLine()
        blankLine()

        if (modelFields.any { it.hasAnyValidationConstraint() } || linkedFields.isNotEmpty() || presenceRules.isNotEmpty()) {

            appendLine("    dialogForm = form(this.dialogFormModel, (schemaPath) => {")

            modelFields.forEach { `render dialogForm field`(it) }

            presenceRules.forEach { `render conditional presence rule`(it) }

            linkedFields.forEach { fieldDef ->

                val fieldLinkedTo = fieldDef.classFieldDef.fieldLinkedTo!!

                addImport("@angular/forms/signals", "disabled")

                appendLine("        disabled(schemaPath.${fieldDef.classFieldDef.classFieldName}, ({valueOf}) => valueOf(schemaPath.${fieldLinkedTo.classFieldName}) !== ${fieldLinkedTo.fieldType}.OTHER);")

            }

            appendLine("    });")

        } else {

            appendLine("    dialogForm = form(this.dialogFormModel);")

        }

    }


    /**
     * A breach is an error on the dependent field, which is re-evaluated when either value changes. The controlling
     * value is read from the form model if it is there, otherwise from the fetched DTO, where the condition counts
     * as not met until the DTO has loaded.
     */
    private fun `render conditional presence rule`(rule: ConditionalPresenceRuleDef) {

        val dependentName = rule.dependentFieldName
        val whenName = rule.whenFieldName
        val enumDef = rule.whenEnumDef
        val dependentFieldDef = modelFields.single { it.fieldName.value == dependentName }
        val whenInModel = whenName in modelFieldNames

        addImport("@angular/forms/signals", "validate")
        addImport(enumDef.typescriptImport)

        val valuesArray = rule.values.joinToString(", ") { "${enumDef.uqcn}.$it" }

        val shownValues = rule.values.map { value ->
            val enumValueDef = enumDef.enumValueDefs.single { it.name == value }
            if (enumDef.withEnumSelectionOptions) (enumValueDef.displayName?.value ?: value) else value
        }

        val label = dependentFieldDef.fieldLabel?.toString() ?: dependentName
        val whenLabel = modelFields.firstOrNull { it.fieldName.value == whenName }?.fieldLabel?.toString()
            ?: rule.whenFieldDef.classFieldDef.displayName?.value
            ?: whenName

        val message = when (rule.kind) {
            ConditionalPresenceKind.REQUIRED_UNLESS -> "$label is required unless $whenLabel is ${readableList(shownValues)}."
            ConditionalPresenceKind.FORBIDDEN_WHEN -> "$label must be empty when $whenLabel is ${readableList(shownValues)}."
        }.replace("\\", "\\\\").replace("'", "\\'")

        val path = if (dependentFieldDef.isTypeahead) {
            addImport("@angular/forms/signals", "SchemaPath")
            "schemaPath.$dependentName as unknown as SchemaPath<any>"
        } else {
            "schemaPath.$dependentName"
        }

        // A typeahead is present only with a selected object, text only when not blank.
        val present = if (dependentFieldDef.isTypeahead) {
            "!!v && typeof v === 'object'"
        } else {
            "v !== null && v !== undefined && (typeof v !== 'string' || v.trim() !== '')"
        }

        val controllingValue = if (whenInModel) "valueOf(schemaPath.$whenName)" else "dto.$whenName"

        // Until the fetched DTO has loaded the condition is not met, so there is no error to flash.
        val dtoLine = if (whenInModel) "" else "            const dto = this.fetchedDto();\n            if (!dto) {\n                return null;\n            }\n"

        val breached = when (rule.kind) {
            ConditionalPresenceKind.REQUIRED_UNLESS -> "!present && !isOneOf"
            ConditionalPresenceKind.FORBIDDEN_WHEN -> "present && isOneOf"
        }

        val parameters = if (whenInModel) "{value, valueOf}" else "{value}"

        append("        validate($path, ($parameters) => {\n")
        append(dtoLine)
        append("            const v = value();\n")
        append("            const present = $present;\n")
        append("            const isOneOf = ([$valuesArray] as unknown[]).includes($controllingValue);\n")
        append("            return $breached\n")
        append("                ? { kind: '${rule.kind.functionName}', message: '$message' }\n")
        append("                : null;\n")
        append("        });\n")

    }


    private fun readableList(values: List<String>): String {

        return if (values.size <= 1) {
            values.joinToString("")
        } else {
            values.dropLast(1).joinToString(", ") + " or " + values.last()
        }

    }


    private fun `render async validation`(angularFormFieldDef: AngularFormFieldDef) {

        val asyncValidatorDef = angularFormFieldDef.asyncValidatorDef ?: return
        val classFieldDef = angularFormFieldDef.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val typeaheadDef = classFieldDef.typeaheadDef
        val requestDtoName = asyncValidatorDef.asyncValidationDtoName

        addImport("@angular/forms/signals", "validateAsync")
        addImport("@angular/core/rxjs-interop", "rxResource")
        addImport(asyncValidatorDef.asyncValidationDtoTypescriptImport)
        addImport(asyncValidatorDef.apiServiceTypescriptImport)

        // The request DTO is keyed by the unique index's entity field, which can differ from the form field's name.
        val requestFieldName = asyncValidatorDef.requestFieldNames.singleOrNull() ?: classFieldName

        val valueExpression = if (typeaheadDef == null) "value()" else "value().${typeaheadDef.esDocIdFieldName}"

        // An empty number input is null, which is not the same as zero.
        val hasValueExpression = if (angularFormFieldDef.isNumberInput) "value() !== null" else "!!value()"

        // Where case is ignored, a value differing only in case from the fetched one is the row's own, which the
        // exists check, knowing nothing of the row, would report as taken.
        val isNotOwnValue = if (asyncValidatorDef.ignoresCase && angularFormDef.fetchForEditDtoDef != null) {
            " && value().toLowerCase() !== this.fetchedDto()?.$classFieldName?.toLowerCase()"
        } else {
            ""
        }

        // The check is skipped until the user has changed the field, so that an unchanged value, which already
        // exists, is not reported as a duplicate of itself.
        append("""
            |        validateAsync(schemaPath.$classFieldName, {
            |            params: ({value}) => $hasValueExpression$isNotOwnValue ? { $requestFieldName: $valueExpression } as $requestDtoName : undefined,
            |            factory: (requestParams) => rxResource({
            |                params: requestParams,
            |                stream: ({params}) => this.${asyncValidatorDef.apiServiceFieldName}.${asyncValidatorDef.existsByFunctionName}(params),
            |            }),
            |            when: ({state}) => state.dirty(),
            |            onSuccess: (response) => response.invalid ? { kind: 'notUnique', message: response.message } : null,
            |            onError: () => null,
            |        });
            |""".trimMargin())

    }


    private fun `render dialogForm field`(angularFormFieldDef: AngularFormFieldDef) {

        val classFieldDef = angularFormFieldDef.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val fieldLabel = angularFormFieldDef.fieldLabel

        `render async validation`(angularFormFieldDef)

        if (angularFormFieldDef.isTypeahead) {

            if (!classFieldDef.nullable) {

                addImport("@angular/forms/signals", "SchemaPath")
                addImport("@angular/forms/signals", "validate")

                // The model holds the typeahead's value as any, which Signal Forms types as a tree of fields rather than a leaf.
                append("""
                    |        validate(schemaPath.$classFieldName as unknown as SchemaPath<any>, ({value}) => {
                    |            return value() && typeof value() === 'object'
                    |                ? null
                    |                : { kind: 'required', message: '$fieldLabel is required.' };
                    |        });
                    |""".trimMargin())

            }

            return

        }

        // A checkbox is valid when unchecked.
        if (!angularFormFieldDef.isCheckbox
            && (classFieldDef.hasValidationConstraint(NotNullConstraintDef::class.java)
                || classFieldDef.hasValidationConstraint(NotBlankConstraintDef::class.java))
        ) {

            addImport("@angular/forms/signals", "required")

            appendLine("        required(schemaPath.$classFieldName, { message: '$fieldLabel is required.' });")

        }

        if (classFieldDef.hasValidationConstraint(EmailConstraintDef::class.java)) {

            addImport("@angular/forms/signals", "email")

            appendLine("        email(schemaPath.$classFieldName, { message: '$fieldLabel must be valid.' });")

        }

        if (classFieldDef.hasValidationConstraint(UrlConstraintDef::class.java)) {

            addImport("@angular/forms/signals", "validate")

            append("""
                |        validate(schemaPath.$classFieldName, ({value}) => {
                |            if (!value()) {
                |                return null;
                |            }
                |            try {
                |                new URL(value());
                |                return null;
                |            } catch {
                |                return { kind: 'invalidUrl', message: '$fieldLabel must be a valid URL.' };
                |            }
                |        });
                |""".trimMargin())

        }

        if (classFieldDef.hasValidationConstraint(PeriodConstraintDef::class.java)) {

            addImport("@angular/forms/signals", "validate")

            // The same syntax that java.time.Period.parse accepts, such as P1Y2M3D or P2W. The back end rejects anything else.
            append($$"""
                |        validate(schemaPath.$$classFieldName, ({value}) => {
                |            if (!value()) {
                |                return null;
                |            }
                |            return /^[-+]?P(?=.*[YMWD])([-+]?\d+Y)?([-+]?\d+M)?([-+]?\d+W)?([-+]?\d+D)?$/i.test(value())
                |                ? null
                |                : { kind: 'invalidPeriod', message: '$$fieldLabel must be a valid period, such as P1Y2M3D.' };
                |        });
                |""".trimMargin())

        }

        (classFieldDef.fieldType as? BigDecimalFieldType)?.let { bigDecimalFieldType ->

            addImport("@angular/forms/signals", "validate")

            val pattern = BigDecimalFormPattern.regexFor(bigDecimalFieldType)
            val integerDigits = bigDecimalFieldType.integerDigits
            val scale = bigDecimalFieldType.scale

            append($$"""
                |        validate(schemaPath.$$classFieldName, ({value}) => {
                |            if (!value()) {
                |                return null;
                |            }
                |            return /$$pattern/.test(value())
                |                ? null
                |                : { kind: 'invalidBigDecimal', message: '$$fieldLabel must be a decimal number with at most $$integerDigits integer digits and at most $$scale decimal digits.' };
                |        });
                |""".trimMargin())

        }

        classFieldDef.minConstraint?.minValue?.let { minValue ->

            addImport("@angular/forms/signals", "min")

            appendLine("        min(schemaPath.$classFieldName, $minValue, { message: '$fieldLabel must be at least $minValue.' });")

        }

        classFieldDef.maxConstraint?.maxValue?.let { maxValue ->

            addImport("@angular/forms/signals", "max")

            appendLine("        max(schemaPath.$classFieldName, $maxValue, { message: '$fieldLabel must not be more than $maxValue.' });")

        }

        classFieldDef.lengthConstraint?.min?.let { minLength ->

            addImport("@angular/forms/signals", "minLength")

            appendLine("        minLength(schemaPath.$classFieldName, $minLength, { message: '$fieldLabel must be at least $minLength characters.' });")

        }

        classFieldDef.lengthConstraint?.max?.let { maxLength ->

            addImport("@angular/forms/signals", "maxLength")

            appendLine("        maxLength(schemaPath.$classFieldName, $maxLength, { message: '$fieldLabel must not be more than $maxLength characters.' });")

        }

    }


    private fun `render class field loading`() {

        this.angularFormDef.fetchForEditDtoDef?.let { fetchForEditDtoDef ->

            append("""
                |
                |
                |    loading = signal(true);
                |
                |
                |    /** The fetched DTO, from which the read-only fields are displayed. */
                |    fetchedDto = signal<${fetchForEditDtoDef.uqcn} | null>(null);
                |""".trimMargin()
            )

        }

    }


    private fun `render class fields for chip fields`() {

        chipFields.forEach { chip ->

            append("""
                |
                |
                |    ${chip.selectedFieldName} = signal<${chip.esDocClassName}[]>([]);
                |""".trimMargin()
            )

        }

    }


    private fun `render class fields for timestamped fields`() {

        timestampedFields.forEach { field ->

            val extraRowFields = field.extraJoinFields.joinToString("") { "\n        ${it.name}: ${if (it.isNumber) "number" else "string"};" }
            val extraModelFields = field.extraJoinFields.joinToString("") { "; ${it.name}: ${it.tsType}" }
            val extraModelValues = field.extraJoinFields.joinToString("") { ", ${it.name}: ${it.emptyValue}" }

            append("""
                |
                |
                |    ${field.joinsFieldName} = signal<{
                |        id: string | null;
                |        entityId: string;
                |        entityName: string;
                |        effectiveFrom: Date | null;
                |        effectiveTo: Date | null;$extraRowFields
                |    }[]>([]);
                |
                |
                |    ${field.joinsFormFieldName} = form(this.${field.joinsFieldName});
                |
                |
                |    ${field.showFormSignalName} = signal(false);
                |
                |
                |    ${field.addModelFieldName} = signal<{ entity: ${field.esDocClassName} | null; effectiveFrom: Date | null; effectiveTo: Date | null$extraModelFields }>({ entity: null, effectiveFrom: null, effectiveTo: null$extraModelValues });
                |
                |
                |    ${field.addFormFieldName} = form(this.${field.addModelFieldName});
                |""".trimMargin())

        }

    }


    private fun `render class fields for linked fields`() {

        linkedFields.forEach { fieldDef ->

            val fieldLinkedTo = fieldDef.classFieldDef.fieldLinkedTo!!

            append("""
                |
                |
                |    ${fieldDef.classFieldDef.classFieldName}IsVisible = computed(() => this.dialogFormModel().${fieldLinkedTo.classFieldName} === ${fieldLinkedTo.fieldType}.OTHER);
                |""".trimMargin())

        }

    }


    private fun `render class field dialogRef`() {

        if (this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG) {

            append("""
                |
                |
                |    readonly dialogRef = inject(MatDialogRef<${this.angularFormDef.componentNames.componentName}>);
                |""".trimMargin()
            )

        }

    }


    private fun `render class field context`() {

        this.angularFormDef.context?.let { context ->

            append("""
                |
                |
                |    private readonly context = inject<${context.uqcn}>(MAT_DIALOG_DATA);
                |""".trimMargin()
            )

        }

    }


    private fun `render class field router`() {

        this.angularFormDef.onSuccessUrl?.let {

            append("""
                |
                |
                |    private readonly router = inject(Router);
                |""".trimMargin()
            )

        }

    }


    private fun `render function ngOnInit`() {

        val fetchForEditDtoDef = this.angularFormDef.fetchForEditDtoDef ?: return

        append("""
            |
            |
            |    ngOnInit() {
            |
            |        this.formService.fetchForEdit(this.entityId()).subscribe({
            |            next: (dto: ${fetchForEditDtoDef.uqcn}) => {
            |                this.fetchedDto.set(dto);
            |                this.dialogFormModel.update(model => ({
            |                    ...model,
            |""".trimMargin()
        )

        modelFields.sortedBy { it.fieldName }.forEach { angularFormFieldDef ->

            val classFieldDef = angularFormFieldDef.classFieldDef
            val formFieldName = angularFormFieldDef.fieldName

            // The DTO holds a foreign key as an EntityRef object. A select's value is the id within it, a typeahead's is
            // the object itself, and any other foreign key field is skipped.
            if (angularFormFieldDef.selectOptionsDef != null) {
                if (classFieldDef.nullable) {
                    appendLine("                    ${formFieldName}: dto.${formFieldName}?.id ?? null,")
                } else {
                    appendLine("                    ${formFieldName}: dto.${formFieldName}.id,")
                }
            } else if (classFieldDef.typeaheadDef != null || classFieldDef.fieldType !is ForeignKeyFieldType) {
                if (classFieldDef.nullable) {
                    appendLine("                    ${formFieldName}: dto.${formFieldName} ?? model.${formFieldName},")
                } else {
                    appendLine("                    ${formFieldName}: dto.${formFieldName},")
                }
            }

        }

        append("""
            |                }));
            |""".trimMargin())

        chipFields.forEach { chip ->
            appendLine("                this.${chip.selectedFieldName}.set(dto.${chip.fetchForEditDtoFieldName}.map(r => ({")
            appendLine("                    ${chip.esDocIdFieldName}: r.${chip.esDocIdFieldName},")
            appendLine("                    ${chip.searchTermFieldName}: r.displayName,")
            appendLine("                })));")
        }

        timestampedFields.forEach { field ->
            appendLine("                this.${field.joinsFieldName}.set(dto.${field.fetchForEditDtoFieldName}?.map(e => ({")
            appendLine("                    id: e.id,")
            appendLine("                    entityId: e.entityId,")
            appendLine("                    entityName: e.displayName,")
            appendLine("                    effectiveFrom: e.effectiveFrom ? new Date(e.effectiveFrom) : null,")
            appendLine("                    effectiveTo: e.effectiveTo ? new Date(e.effectiveTo) : null,")
            field.extraJoinFields.forEach { extra ->
                appendLine("                    ${extra.name}: e.${extra.name} ?? ${extra.defaultValue},")
            }
            appendLine("                })) ?? []);")
        }

        append("""
            |                this.loading.set(false);
            |            },
            |            error: (err) => {
            |                this.problemDetail.set(err.error);
            |                this.loading.set(false);
            |            }
            |        });
            |
            |    }
            |""".trimMargin()
        )

    }


    private fun `render free list methods`() {

        freeListFields.forEach { fieldDef ->

            val classFieldName = fieldDef.classFieldDef.classFieldName

            append("""
                |
                |
                |    ${fieldDef.freeListAddMethodName}(event: MatChipInputEvent): void {
                |        const item = (event.value || '').trim();
                |        if (item) {
                |            this.dialogForm.$classFieldName().value.update(items => [...items, item]);
                |        }
                |        event.chipInput.clear();
                |    }
                |
                |
                |    ${fieldDef.freeListRemoveMethodName}(index: number): void {
                |        this.dialogForm.$classFieldName().value.update(items => items.filter((_, i) => i !== index));
                |    }
                |""".trimMargin())

        }

    }


    private fun `render chip entity methods`() {

        chipFields.forEach { chip ->

            append("""
                |
                |
                |    ${chip.addMethodName}(entity: ${chip.esDocClassName}): void {
                |        this.${chip.selectedFieldName}.update(selected =>
                |            selected.some(e => e.${chip.esDocIdFieldName} === entity.${chip.esDocIdFieldName}) ? selected : [...selected, entity]
                |        );
                |    }
                |
                |
                |    ${chip.removeMethodName}(entity: ${chip.esDocClassName}): void {
                |        this.${chip.selectedFieldName}.update(selected => selected.filter(e => e.${chip.esDocIdFieldName} !== entity.${chip.esDocIdFieldName}));
                |    }
                |""".trimMargin())

        }

    }


    private fun `render timestamped join methods`() {

        timestampedFields.forEach { field ->

            val effectiveFromValue = if (field.isManagedBySystem) "null" else "model.effectiveFrom"
            val effectiveToValue = if (field.isManagedBySystem) "null" else "model.effectiveTo"
            val extraRowValues = field.extraJoinFields.joinToString("") { "\n                ${it.name}: model.${it.name} ?? ${it.defaultValue}," }
            val extraModelValues = field.extraJoinFields.joinToString("") { ", ${it.name}: ${it.emptyValue}" }
            val emptyModel = "{ entity: null, effectiveFrom: null, effectiveTo: null$extraModelValues }"

            append("""
                |
                |
                |    ${field.confirmMethodName}(): void {
                |
                |        const model = this.${field.addModelFieldName}();
                |        const entity = model.entity;
                |        if (!entity) return;
                |        if (this.${field.joinsFieldName}().some(j => j.entityId === entity.${field.esDocIdFieldName})) return;
                |        this.${field.joinsFieldName}.update(joins => [...joins, {
                |                id: null,
                |                entityId: entity.${field.esDocIdFieldName},
                |                entityName: entity.${field.searchTermFieldName},
                |                effectiveFrom: $effectiveFromValue,
                |                effectiveTo: $effectiveToValue,$extraRowValues
                |        }]);
                |        this.${field.addModelFieldName}.set($emptyModel);
                |        this.${field.showFormSignalName}.set(false);
                |
                |    }
                |
                |
                |    ${field.removeMethodName}(index: number): void {
                |
                |        this.${field.joinsFieldName}.update(joins => joins.filter((_, i) => i !== index));
                |
                |    }
                |
                |
                |    ${field.cancelMethodName}(): void {
                |
                |        this.${field.addModelFieldName}.set($emptyModel);
                |        this.${field.showFormSignalName}.set(false);
                |
                |    }
                |""".trimMargin())

        }

    }


    private fun `render function onSubmit`() {

        append("""
            |
            |
            |    async onSubmit(e: Event) {
            |
            |        e.preventDefault();
            |
            |        this.problemDetail.set(null);
            |
            |        await submit(this.dialogForm, async (form) => {
            |
            |            const value = form().value();
            |""".trimMargin())

        `render requestDto construction`()

        if (this.angularFormDef.delegateFormSubmission.value) {

            appendLine("            this.onFormSubmission.emit(requestDto);")

        } else {

            `render formService request`()

        }

        blankLine()
        appendLine("        });")
        blankLine()
        appendLine("    }")

    }


    private fun `render requestDto construction`() {

        val requestDtoType = this.angularFormDef.requestDtoDef.uqcn

        if (angularFormDef.context == null && typeaheadFields.isEmpty() && localDateFields.isEmpty() && chipFields.isEmpty() && timestampedFields.isEmpty()) {

            appendLine("            const requestDto = value as $requestDtoType;")
            return

        }

        appendLine("            const requestDto = {")
        appendLine("                ...value,")

        // The context comes from the dialog data, not from a form field.
        this.angularFormDef.context?.let {
            appendLine("                context: this.context,")
        }

        typeaheadFields.forEach { fieldDef ->

            val typeaheadDef = fieldDef.classFieldDef.typeaheadDef!!

            appendLine("                ${fieldDef.fieldName}: value.${fieldDef.fieldName}.${typeaheadDef.esDocIdFieldName},")

        }

        // The calendar yields a date object, but the request carries an ISO date such as 2026-01-15.
        localDateFields.forEach { fieldDef ->
            appendLine("                ${fieldDef.fieldName}: (value.${fieldDef.fieldName} as any)?.toISODate?.() ?? value.${fieldDef.fieldName},")
        }

        chipFields.forEach { chip ->
            appendLine("                ${chip.requestDtoFieldName}: this.${chip.selectedFieldName}().map(e => e.${chip.esDocIdFieldName}),")
        }

        timestampedFields.forEach { field ->
            appendLine("                ${field.requestDtoFieldName}: this.${field.joinsFieldName}().map(j => ({")
            appendLine("                    id: j.id,")
            appendLine("                    ${field.joinEntityIdFieldName}: j.entityId,")
            appendLine("                    effectiveFrom: j.effectiveFrom?.toISOString() ?? null,")
            appendLine("                    effectiveTo: j.effectiveTo?.toISOString() ?? null,")
            field.extraJoinFields.forEach { extra ->
                appendLine("                    ${extra.name}: j.${extra.name},")
            }
            appendLine("                })),")
        }

        appendLine("            } as $requestDtoType;")

    }


    private fun `render formService request`() {

        appendLine("")
        appendLine("            try {")
        val assignDto = if (angularFormDef.formPurpose == FormPurpose.create) "const dto = " else ""

        appendLine("                ${assignDto}await firstValueFrom(this.formService.${angularFormDef.onSubmitServiceFunctionName}(requestDto));")

        `render success handling`()

        appendLine("            } catch (err: any) {")

        `render error handling`()

        appendLine("            }")

    }


    private fun `render success handling`() {

        val onSuccessUrl = this.angularFormDef.onSuccessUrl

        if (onSuccessUrl.isNullOrEmpty()) {

            when (this.angularFormDef.inlineFormOrDialog) {

                InlineFormOrDialog.INLINE_FORM -> {

                    if (this.angularFormDef.isEntityCreateForm) {
                        appendLine("                this.onSuccess.emit(dto);")
                    } else if (this.angularFormDef.emitEventOnSuccess.value) {
                        appendLine("                this.onSuccess.emit();")
                    }

                }

                InlineFormOrDialog.DIALOG -> {

                    if (this.angularFormDef.emitEventOnSuccess.value) {
                        appendLine("                this.onSuccess.emit();")
                    } else {
                        appendLine("                this.dialogRef.close(true);")
                    }

                }

            }

            return

        }

        when (this.angularFormDef.formPurpose) {

            FormPurpose.create -> {

                if (this.angularFormDef.isEntityCreateForm) {

                    append("""
                        |                this.onSuccess.emit(dto);
                        |                if (this.navigateOnSuccess()) {
                        |                    this.router.navigate(['$onSuccessUrl', dto.id]);
                        |                }
                        |""".trimMargin())

                } else {

                    appendLine("                this.router.navigate(['$onSuccessUrl', dto.id]);")

                }

            }

            FormPurpose.edit -> appendLine("                this.router.navigate(['$onSuccessUrl', this.entityId()]);")

            else -> appendLine("                this.router.navigate(['$onSuccessUrl']);")

        }

    }


    private fun `render error handling`() {

        if (this.angularFormDef.emitEventOnError.value) {
            appendLine("                this.onErrorEvent.emit(err);")
        } else {
            appendLine("                this.problemDetail.set(err.error);")
        }

    }


    private fun `render function onCancel`() {

        when (this.angularFormDef.inlineFormOrDialog) {

            InlineFormOrDialog.DIALOG -> {

                append("""
                    |
                    |
                    |    onCancel(): void {
                    |        this.dialogRef.close();
                    |    }
                    |""".trimMargin())

            }

            InlineFormOrDialog.INLINE_FORM -> {

                append("""
                    |
                    |
                    |    onCancelClicked(): void {
                    |        this.onCancel.emit();
                    |    }
                    |""".trimMargin())

            }

        }

    }


}

package org.maiaframework.showcase

import org.maiaframework.gen.spec.definition.HazelcastPopulationMode
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EsDocMappingTypes
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.JoinType
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.flags.AllowDeleteAll
import org.maiaframework.gen.spec.definition.flags.AllowFindAll
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.HasSingleEffectiveRecord
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.flags.WithGeneratedDto
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.lang.FieldTypes


@Suppress("unused")
class MaiaShowcaseSpec : AbstractSpec(AppKey("maia")) {


    private val partySpec = MaiaShowcasePartySpec()


    val someEnumDef = enumDef("org.maiaframework.showcase.enums.SomeEnum") {
        withTypescript(withEnumSelectionOptions = true)
        value("OK") {
            displayName = "OK"
            description = "All good"
        }
        value("NOT_OK") {
            displayName = "Not OK"
            displayName = "Not so good"
        }
    }


    val someStringTypeDef = stringType("org.maiaframework.showcase.types", "SomeStringType") {
        alwaysLowerCase()
    }


    val someStringValueClassDef = stringValueClass("org.maiaframework.showcase.types", "SomeStringValueClass") {}


    val someProvidedStringTypeDef = stringType("org.maiaframework.showcase.types.SomeProvidedStringType") {
        provided()
    }


    val emailAddressStringType = stringType("org.maiaframework.domain.contact", "EmailAddress") {
        provided()
    }


    val someIntTypeDef = intType("org.maiaframework.showcase.types", "SomeIntType")


    val someProvidedIntTypeDef = intType("org.maiaframework.showcase.types.SomeProvidedIntType") {
        provided()
    }


    val someLongTypeDef = longType("org.maiaframework.showcase.types", "SomeLongType")


    val someProvidedLongTypeDef = longType("org.maiaframework.showcase.types.SomeProvidedLongType") {
        provided()
    }


    val someBooleanTypeDef = booleanType("org.maiaframework.showcase.types", "SomeBooleanType")


    val someProvidedBooleanTypeDef = booleanType("org.maiaframework.showcase.types.SomeProvidedBooleanType") {
        provided()
    }


    val someDataClass = dataClass(
        "org.maiaframework.showcase.dataclasses",
        "SomeDataClass"
    ) {
        field("someStringField", FieldTypes.string)
        field("someOptionalBooleanField", FieldTypes.boolean).nullable()
    }


    val simpleResponseDtoDef = simpleResponseDto("org.maiaframework.showcase.simple", "Simple") {
        field("someString", FieldTypes.string)
        field("someInt", FieldTypes.int) { nullable() }
        field("someBoolean", FieldTypes.boolean) { nullable() }
    }


    val feedbackRequestDtoDef = requestDto(
        "org.maiaframework.showcase.dialog",
        "Feedback",
        requestMappingPath = "/api/feedback",
        withGeneratedEndpoint = false
    ) {
        field("comment", FieldTypes.string)
        field("rating", FieldTypes.int) {
            withMinSize(1)
            withMaxSize(5)
        }
    }


    val feedbackFormDef = angularForm(feedbackRequestDtoDef) {
        asDialog("Send Feedback")
        delegateFormSubmission()
        formPurpose(FormPurpose.submit)
        field("comment") {
            withLabel("Comment")
            withNotBlankConstraint()
        }
        field("rating") {
            withLabel("Rating")
        }
        submitButtonText("Send")
    }


    val loginRequestDtoDef = requestDto(
        "org.maiaframework.showcase.login",
        "Login",
        requestMappingPath = "/api/login",
        withGeneratedEndpoint = false
    ) {
        field("emailAddress", FieldTypes.string) {
            withEmailConstraint()
        }
        field("password", FieldTypes.string) {
            masked()
        }
    }


    val loginFormDef = angularForm(loginRequestDtoDef) {
        delegateFormSubmission()
        formPurpose(FormPurpose.submit)
        field("emailAddress") {
            withLabel("Email Address")
            withoutSeparateFieldLabel()
            withPlaceholder("Email Address...")
            withHtmlAutocompleteAttribute("username")
        }
        field("password") {
            withLabel("Password")
            withoutSeparateFieldLabel()
            withPlaceholder("Password...")
            withHtmlAutocompleteAttribute("current-password")
            withHtmlInputType(HtmlInputType.password)
        }
        submitButtonText("Log in")
    }


    val effectiveTimestampEntityDef = entity(
        "org.maiaframework.showcase.effective_dated",
        "EffectiveTimestamp",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        withEffectiveTimestamps(hasSingleEffectiveRecord = true)
        field("someString", FieldTypes.string) {
            editableByUser()
            lengthConstraint(max = 100)
        }
        index {
            withFieldAscending("someString")
        }
    }


    val allFieldTypesEntityDef = entity(
        "org.maiaframework.showcase.all_field_types",
        "AllFieldTypes",
        deletable = Deletable.TRUE,
        allowFindAll = AllowFindAll.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false
    ) {
        field("someBigDecimal", FieldTypes.bigDecimal) {
            fieldDisplayName("Some BigDecimal")
        }
        field("someBigDecimalModifiable", FieldTypes.bigDecimal(10, 2)) {
            fieldDisplayName("Some BigDecimal Modifiable")
            editableByUser()
        }
        field("someBigDecimalNullable", FieldTypes.bigDecimal) {
            fieldDisplayName("Some BigDecimal Nullable")
            editableByUser()
            nullable()
        }
        field("someBoolean", FieldTypes.boolean) {
            fieldDisplayName("Some Boolean")
        }
        field("someBooleanNullable", FieldTypes.boolean) {
            fieldDisplayName("Some Boolean Nullable")
            nullable()
        }
        field("someBooleanType", someBooleanTypeDef) {
            fieldDisplayName("Some Boolean Type")
        }
        field("someBooleanTypeNullable", someBooleanTypeDef) {
            fieldDisplayName("Some Boolean Type Nullable")
            nullable()
        }
        field("someBooleanTypeProvided", someProvidedBooleanTypeDef) {
            fieldDisplayName("Some Boolean Type Provided")
        }
        field("someBooleanTypeProvidedNullable", someProvidedBooleanTypeDef) {
            fieldDisplayName("Some Boolean Type Provided Nullable")
            nullable()
        }
        field("someInstant", FieldTypes.instant) {
            fieldDisplayName("Some Instant")
        }
        field("someInstantNullable", FieldTypes.instant) {
            fieldDisplayName("Some Instant Nullable")
            nullable()
        }
        field("someInstantModifiable", FieldTypes.instant) {
            fieldDisplayName("Some Instant Modifiable")
            editableByUser()
        }
        field("someInstantModifiableNullable", FieldTypes.instant) {
            fieldDisplayName("Some Instant Modifiable Nullable")
            editableByUser()
            nullable()
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
        }
        field("someIntModifiable", FieldTypes.int) {
            fieldDisplayName("Some Int Modifiable")
            editableByUser()
        }
        field("someIntNullable", FieldTypes.int) {
            fieldDisplayName("Some Int Nullable")
            editableByUser()
            nullable()
        }
        field("someIntType", someIntTypeDef) {
            fieldDisplayName("Some Int Type")
            unique(withExistsEndpoint = true)
        }
        field("someIntTypeNullable", someIntTypeDef) {
            fieldDisplayName("Some Int Type Nullable")
            nullable()
        }
        field("someIntTypeProvided", someProvidedIntTypeDef) {
            fieldDisplayName("Some Int Type Provided")
        }
        field("someIntTypeProvidedNullable", someProvidedIntTypeDef) {
            fieldDisplayName("Some Int Type Provided Nullable")
            nullable()
        }
        field("someLongType", someLongTypeDef) {
            fieldDisplayName("Some Long Type")
            unique(withExistsEndpoint = true)
        }
        field("someLongTypeNullable", someLongTypeDef) {
            fieldDisplayName("Some Long Type Nullable")
            nullable()
        }
        field("someLongTypeProvided", someProvidedLongTypeDef) {
            fieldDisplayName("Some Long Type Provided")
        }
        field("someLongTypeProvidedNullable", someProvidedLongTypeDef) {
            fieldDisplayName("Some Long Type Provided Nullable")
            nullable()
        }
        field("someLocalDateModifiable", FieldTypes.localDate) {
            fieldDisplayName("Some LocalDate Modifiable")
            editableByUser()
        }
        field("somePeriodModifiable", FieldTypes.period) {
            fieldDisplayName("Some Period Modifiable")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("somePeriodNullable", FieldTypes.period) {
            fieldDisplayName("Some Period Nullable")
            nullable()
            lengthConstraint(max = 100)
        }
        field("someEnum", someEnumDef) {
            fieldDisplayName("Some Enum")
            lengthConstraint(max = 100)
        }
        field("someEnumNullable", someEnumDef) {
            fieldDisplayName("Some Enum Nullable")
            nullable()
            lengthConstraint(max = 100)
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            unique(withExistsEndpoint = true)
            lengthConstraint(max = 100)
        }
        field("someStringModifiable", FieldTypes.string) {
            fieldDisplayName("Some String Modifiable")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("someStringNullable", FieldTypes.string) {
            fieldDisplayName("Some String Nullable")
            nullable()
            unique(withExistsEndpoint = true)
            lengthConstraint(max = 100)
        }
        field("someStringType", someStringTypeDef) {
            fieldDisplayName("Some String Type")
            unique(withExistsEndpoint = true)
            lengthConstraint(max = 100)
        }
        field("someStringTypeNullable", someStringTypeDef) {
            fieldDisplayName("Some String Type Nullable")
            nullable()
            lengthConstraint(max = 100)
        }
        field("someProvidedStringType", someProvidedStringTypeDef) {
            fieldDisplayName("Some Provided String Type")
            lengthConstraint(max = 100)
        }
        field("someProvidedStringTypeNullable", someProvidedStringTypeDef) {
            fieldDisplayName("Some Provided String Type Nullable")
            nullable()
            lengthConstraint(max = 100)
        }
        // TODO uncomment and fix
//        field("someListOfEnums", fieldListOf(someEnumDef))
//        field("someListOfInstants", fieldListOf(FieldTypes.instant))
//        field("someListOfLocalDates", fieldListOf(FieldTypes.localDate))
//        field("someListOfPeriods", fieldListOf(FieldTypes.period))
        field("someListOfStrings", fieldListOf(FieldTypes.string)) {
            fieldDisplayName("Some List Of Strings")
            editableByUser()
        }
//        field("someListOfStringTypes", fieldListOf(someStringTypeDef))
//        field("someMapOfStringToInteger", mapOfString().to(Fqcn.INT))
//        field("someMapOfStringTypeToStringType", fieldMapOf(someStringTypeDef).to(someStringTypeDef))
//        field("someDto", simpleResponseDtoDef)
//        field("someDtoNullable", simpleResponseDtoDef) { nullable() }
        field_createdById(partySpec.partyEntityDef)
        field_createdByUsername()
        field_lastModifiedById(partySpec.partyEntityDef)
        field_lastModifiedByUsername()
        field_lastModifiedTimestamp()
        index {
            withFieldAscending("someStringModifiable")
            withFieldAscending("someBoolean")
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val allFieldTypesViewPageDef = entityViewPage(allFieldTypesEntityDef)


    val allFieldTypesEditPageDef = entityEditPage(allFieldTypesEntityDef)


    val allFieldTypesCreatePageDef = entityCreatePage(allFieldTypesEntityDef)


    val allFieldTypesSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.all_field_types",
        "AllFieldTypes",
        allFieldTypesEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someBoolean")
        field("someBooleanNullable")
        field("someBooleanType")
        field("someBooleanTypeNullable")
        field("someBooleanTypeProvided")
        field("someBooleanTypeProvidedNullable")
        field("someInstant")
        field("someInstantNullable")
        field("someInstantModifiable")
        field("someInstantModifiableNullable")
        field("someInt")
        field("someIntModifiable")
        field("someIntNullable")
        field("someIntType")
        field("someIntTypeNullable")
        field("someIntTypeProvided")
        field("someIntTypeProvidedNullable")
        field("someBigDecimal")
        field("someBigDecimalModifiable")
        field("someBigDecimalNullable")
        field("someLongType")
        field("someLongTypeNullable")
        field("someLongTypeProvided")
        field("someLongTypeProvidedNullable")
        field("someLocalDateModifiable")
        field("somePeriodModifiable")
        field("somePeriodNullable")
        field("someEnum")
        field("someEnumNullable")
        field("someString")
        field("someStringModifiable")
        field("someStringNullable")
        field("someStringType")
        field("someStringTypeNullable")
        field("someProvidedStringType")
        field("someProvidedStringTypeNullable")
        // TODO uncomment and fix
//        field("someListOfEnums")
//        field("someListOfInstants")
//        field("someListOfLocalDates")
//        field("someListOfPeriods")
        field("someListOfStrings")
//        field("someListOfStringTypes")
//        field("someMapOfStringToInteger")
//        field("someMapOfStringTypeToStringType")
//        field("someDto")
//        field("someDtoNullable")
        field("createdBy", "createdBy.id")
        field("createdByUsername")
        field("lastModifiedBy", "lastModifiedBy.id")
        field("lastModifiedByUsername")
        field("lastModifiedTimestamp")
    }


    val allFieldTypesBlotterDef = blotter(
        allFieldTypesSearchableDtoDef,
        entityCreatePageDef = allFieldTypesCreatePageDef,
        entityViewPageDef = allFieldTypesViewPageDef,
        entityEditPageDef = allFieldTypesEditPageDef,
    ) {
        editActionColumn()
        columnFromDto("someBoolean")
        columnFromDto("someBooleanNullable")
        columnFromDto("someBooleanType")
        columnFromDto("someBooleanTypeNullable")
        columnFromDto("someBooleanTypeProvided")
        columnFromDto("someBooleanTypeProvidedNullable")
        columnFromDto("someInstant")
        columnFromDto("someInstantNullable")
        columnFromDto("someInstantModifiable")
        columnFromDto("someInstantModifiableNullable")
        columnFromDto("someInt")
        columnFromDto("someIntModifiable")
        columnFromDto("someIntNullable")
        columnFromDto("someIntType")
        columnFromDto("someIntTypeNullable")
        columnFromDto("someIntTypeProvided")
        columnFromDto("someIntTypeProvidedNullable")
        columnFromDto("someBigDecimal")
        columnFromDto("someBigDecimalModifiable")
        columnFromDto("someBigDecimalNullable")
        columnFromDto("someLongType")
        columnFromDto("someLongTypeNullable")
        columnFromDto("someLongTypeProvided")
        columnFromDto("someLongTypeProvidedNullable")
        columnFromDto("someLocalDateModifiable")
        columnFromDto("somePeriodModifiable")
        columnFromDto("somePeriodNullable")
        columnFromDto("someEnum")
        columnFromDto("someEnumNullable")
        columnFromDto("someString")
        columnFromDto("someStringModifiable")
        columnFromDto("someStringNullable")
        columnFromDto("someStringType")
        columnFromDto("someStringTypeNullable")
        columnFromDto("someProvidedStringType")
        columnFromDto("someProvidedStringTypeNullable")
        // TODO uncomment and fix
//        columnFromDto("someListOfEnums")
//        columnFromDto("someListOfInstants")
//        columnFromDto("someListOfLocalDates")
//        columnFromDto("someListOfPeriods")
        columnFromDto("someListOfStrings")
//        columnFromDto("someListOfStringTypes")
//        columnFromDto("someMapOfStringToInteger")
//        columnFromDto("someMapOfStringTypeToStringType")
//        columnFromDto("someDto")
//        columnFromDto("someDtoNullable")
        columnFromDto("createdBy") { header("Created By ID") }
        columnFromDto("createdByUsername")
        columnFromDto("lastModifiedBy") { header("Last Modified By ID") }
        columnFromDto("lastModifiedByUsername")
        columnFromDto("lastModifiedTimestamp")
        deleteActionColumn()
    }


    val allFieldTypesBlotterPageDef = blotterPage(allFieldTypesBlotterDef)


    val cachedBigDecimalEntityDef = entity(
        "org.maiaframework.showcase.cached_big_decimal",
        "CachedBigDecimal",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        cacheable {  }
        field("someBigDecimal", FieldTypes.bigDecimal)
        field("someBigDecimalScaled", FieldTypes.bigDecimal(10, 2))
        field("someBigDecimalNullable", FieldTypes.bigDecimal) { nullable() }
    }


    val simpleEntityDef = entity(
        "org.maiaframework.showcase.simple",
        "Simple",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        cacheable {  }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(min = 3, max = 100)
            editableByUser()
            unique(withExistsEndpoint = true)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                authority(partySpec.writeAuthority)
                api {}
            }
            update {
                authority(partySpec.writeAuthority)
                api {}
            }
            delete {
                authority(partySpec.writeAuthority)
                api {}
            }
        }
    }


    val simpleSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.simple",
        "Simple",
        entityDef = simpleEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someString")
        field("createdTimestamp")
    }


    val simpleEntityViewPageDef = entityViewPage(simpleEntityDef)


    val simpleEditPageDef = entityEditPage(simpleEntityDef) {
        authority = partySpec.writeAuthority
    }


    val simpleCreatePageDef = entityCreatePage(simpleEntityDef) {
        authority = partySpec.writeAuthority
    }


    val simpleBlotterDef = blotter(
        simpleSearchableDtoDef,
        entityCreatePageDef = simpleCreatePageDef,
        entityViewPageDef = simpleEntityViewPageDef,
        entityEditPageDef = simpleEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        infiniteScroll()

        viewActionColumn()
        editActionColumn()
        columnFromDto("someString")
        columnFromDto("createdTimestamp")
        deleteActionColumn()
    }


    val simpleBlotterPageDef = blotterPage(simpleBlotterDef)


    val historySampleEntityDef = entity(
        "org.maiaframework.showcase.history",
        "HistorySample",
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field_createdById(partySpec.partyEntityDef)
        field_lastModifiedById(partySpec.partyEntityDef)
        field_lastModifiedTimestamp()
        index {
            unique()
            withFieldAscending("someString")
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val historySampleSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.history",
        "HistorySample",
        entityDef = historySampleEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someString")
        field("someInt")
        field("createdTimestamp")
    }


    val historySampleViewPageDef = entityViewPage(historySampleEntityDef)


    val historySampleEditPageDef = entityEditPage(historySampleEntityDef) {
        authority = partySpec.writeAuthority
    }


    val historySampleCreatePageDef = entityCreatePage(historySampleEntityDef) {
        authority = partySpec.writeAuthority
    }


    val historySampleBlotterDef = blotter(
        historySampleSearchableDtoDef,
        entityCreatePageDef = historySampleCreatePageDef,
        entityViewPageDef = historySampleViewPageDef,
        entityEditPageDef = historySampleEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("someString")
        columnFromDto("someInt")
        columnFromDto("createdTimestamp")
        deleteActionColumn()
    }


    val historySampleBlotterPageDef = blotterPage(historySampleBlotterDef)


    val grandparentEntityDef = entity(
        "org.maiaframework.showcase.hierarchy",
        "Grandparent",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false
    ) {
        isAbstract = true
        field_createdById(partySpec.partyEntityDef)
        field_lastModifiedById(partySpec.partyEntityDef)
        field_lastModifiedTimestamp()
    }


    val parentOneEntityDef = entity(
        "org.maiaframework.showcase.hierarchy",
        "ParentOne",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(grandparentEntityDef)
        typeDiscriminator("SUB1")
        field("someString", FieldTypes.string) {
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("someUniqueString", FieldTypes.string) {
            unique()
            editableByUser()
            lengthConstraint(max = 100)
        }
    }


    val parentOneSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.hierarchy",
        "ParentOne",
        entityDef = parentOneEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someString")
        field("someUniqueString")
        field("createdTimestamp")
    }


    val childOneEntityDef = entity(
        "org.maiaframework.showcase.hierarchy",
        "ChildOne",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(parentOneEntityDef)
        typeDiscriminator("CHILD1")
        field("someInt", FieldTypes.int) {
            editableByUser()
        }
    }


    val childOneSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.hierarchy",
        "ChildOne",
        entityDef = childOneEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someInt")
        field("someString")
        field("someUniqueString")
        field("createdTimestamp")
    }


    val parentTwoEntityDef = entity(
        "org.maiaframework.showcase.hierarchy",
        "ParentTwo",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(grandparentEntityDef)
        typeDiscriminator("SUB2")
        field("someInt", FieldTypes.int) {
            editableByUser()
        }
        field("someUniqueString", FieldTypes.string) {
            unique()
            editableByUser()
            lengthConstraint(max = 100)
        }
    }


    val parentTwoSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.hierarchy",
        "ParentTwo",
        entityDef = parentTwoEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someInt")
        field("someUniqueString")
        field("createdTimestamp")
    }


    val historySuperEntityDef = entity(
        "org.maiaframework.showcase.history",
        "HistorySuper",
        deletable = Deletable.TRUE
    ) {
        isAbstract = true
        field_createdById(partySpec.partyEntityDef)
        field_lastModifiedById(partySpec.partyEntityDef)
        field_lastModifiedTimestamp()
    }


    val historySubOneEntityDef = entity(
        "org.maiaframework.showcase.history",
        "HistorySubOne",
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(historySuperEntityDef)
        typeDiscriminator("SUB1")
        field("someString", FieldTypes.string) {
            editableByUser()
            lengthConstraint(max = 100)
        }
    }


    val historySubTwoEntityDef = entity(
        "org.maiaframework.showcase.history",
        "HistorySubTwo",
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(historySuperEntityDef)
        typeDiscriminator("SUB2")
        field("someInt", FieldTypes.int) {
            editableByUser()
        }
    }


    val someVersionedEntityDef = entity(
        "org.maiaframework.showcase.versioned",
        "SomeVersioned",
        versioned = true,
        deletable = Deletable.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        index {
            unique()
            withFieldAscending("someInt")
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val someVersionedEntityCreateDef = entityCreatePage(someVersionedEntityDef)


    val someVersionedViewPageDef = entityViewPage(someVersionedEntityDef)


    val someVersionedEditPageDef = entityEditPage(someVersionedEntityDef)


    val someVersionedSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.versioned",
        "SomeVersioned",
        entityDef = someVersionedEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someString")
        field("someInt")
        field("version")
        field("createdTimestamp")
    }


    val someVersionedBlotterDef = blotter(
        someVersionedSearchableDtoDef,
        entityCreatePageDef = someVersionedEntityCreateDef,
        entityEditPageDef = someVersionedEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        editActionColumn()
        columnFromDto("someString")
        columnFromDto("someInt")
        columnFromDto("version")
        columnFromDto("createdTimestamp")
        deleteActionColumn()
    }


    val someVersionedBlotterPageDef = blotterPage(someVersionedBlotterDef)


    val withOptionalIndexFieldEntityDef = entity(
        "org.maiaframework.showcase.indexed",
        "WithOptionalIndexField",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someOptionalString1", someStringTypeDef) {
            nullable()
            lengthConstraint(max = 100)
        }
        field("someOptionalString2", someStringTypeDef) {
            nullable()
            lengthConstraint(max = 100)
        }
        field("someString", someStringTypeDef) {
            lengthConstraint(max = 100)
        }
        index {
            withFieldAscending("someOptionalString1")
        }
        index {
            withFieldAscending("someOptionalString2")
            withFieldAscending("someString")
        }
    }


    val foreignKeyParentEntityDef = entity(
        "org.maiaframework.showcase.fk",
        "ForeignKeyParent",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someString", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
        field("someInt", FieldTypes.int)
    }


    val foreignKeyEntityDef = entity(
        "org.maiaframework.showcase.fk",
        "ForeignKeyChild",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("parentId", FieldTypes.uuid)
        field("someString", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
    }


    // TODO uncomment and implement
//    val foreignKeyChildSummarySearchableDef = searchableEntityDef("org.maiaframework.showcase.summary_dto", "ForeignKeyChildSummary", entityDef = foreignKeyEntityDef, generateDto = WithGeneratedDto.TRUE)
//            .field("id").and()
//            .field("createdTimestamp").and()
//            .field("someString").and()
//            .field("parentId").and()
//            .lookup(foreignKeyParentEntityDef, localField = "parentId")
//                .lookupField("someString").asDtoField("someForeignString").and()
//                .lookupField("someInt").asDtoField("someForeignInt").and()
//                .and()
//            .build()


    val alphaEntityDef = entity(
        "org.maiaframework.showcase.join",
        "Alpha",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val alphaCreatePageDef = entityCreatePage(alphaEntityDef)


    val alphaViewPageDef = entityViewPage(alphaEntityDef)


    val alphaEditPageDef = entityEditPage(alphaEntityDef)


    val alphaTypeaheadDef = typeahead(
        "org.maiaframework.showcase.join",
        "Alpha",
        alphaEntityDef,
        sortFieldName = "someString",
        searchTermFieldName = "someString",
        indexVersion = 1
    ) {
        idFieldFromEntity(
            dtoFieldName = "id",
            entityFieldName = "id",
            esDocMappingType = EsDocMappingTypes.keyword
        )
        fieldFromEntity(
            dtoFieldName = "someString",
            entityFieldName = "someString",
            esDocMappingType = EsDocMappingTypes.searchAsYouType
        )
    }


    val alphaSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "Alpha",
        entityDef = alphaEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("someString")
        field("someInt")
        field("createdTimestamp")
    }


    val alphaBlotterDef = blotter(
        alphaSearchableDtoDef,
        entityViewPageDef = alphaViewPageDef,
        entityCreatePageDef = alphaCreatePageDef,
        entityEditPageDef = alphaEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto(fieldPathInSourceData = "someString")
        columnFromDto(fieldPathInSourceData = "someInt")
        columnFromDto(fieldPathInSourceData = "createdTimestamp")
        deleteActionColumn()
    }


    val alphaBlotterPageDef = blotterPage(alphaBlotterDef)


    val bravoEntityDef = entity(
        "org.maiaframework.showcase.join",
        "Bravo",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        foreignKey("alpha", alphaEntityDef) {
            fieldDisplayName("Alpha")
            typeaheadField(alphaTypeaheadDef)
            editableByUser()
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val charlieEntityDef = entity(
        "org.maiaframework.showcase.join",
        "Charlie",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        foreignKey("bravo", bravoEntityDef) {
            fieldDisplayName("Bravo")
            editableByUser()
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
        }
        crud {
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val bravoCreatePageDef = entityCreatePage(bravoEntityDef)


    val bravoViewPageDef = entityViewPage(bravoEntityDef)


    val bravoEditPageDef = entityEditPage(bravoEntityDef)


    val bravoSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "Bravo", // TODO rename to BravoSearchable
        entityDef = bravoEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("alpha")
        field("dtoStringFromAlpha", "alpha.someString")
        field("dtoIntFromAlpha", "alpha.someInt")
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    val bravoBlotterDef = blotter(
        bravoSearchableDtoDef,
        entityViewPageDef = bravoViewPageDef,
        entityCreatePageDef = bravoCreatePageDef,
        entityEditPageDef = bravoEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto(dtoFieldName = "alpha", fieldPathInSourceData = "alpha")
        columnFromDto(dtoFieldName = "tableStringFromAlpha", fieldPathInSourceData = "dtoStringFromAlpha")
        columnFromDto(dtoFieldName = "tableStringFromBravo", fieldPathInSourceData = "dtoStringFromBravo")
        columnFromDto(dtoFieldName = "createdTimestamp", fieldPathInSourceData = "createdTimestamp")
        deleteActionColumn()
    }


    val bravoBlotterPageDef = blotterPage(bravoBlotterDef)


    val bravoEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoEs",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = true)
        field("alpha")
        field("dtoStringFromAlpha", "alpha.someString")
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    val bravoEsBlotterDef = blotter(bravoEsSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("alpha")
        columnFromDto("dtoStringFromAlpha")
        columnFromDto("dtoStringFromBravo")
        columnFromDto("dtoIntFromBravo")
        columnFromDto("createdTimestamp")
    }


    val bravoEsBlotterPageDef = blotterPage(bravoEsBlotterDef)


    /**
     * Hazelcast-backed (ADR-0008), scalar fields only: the whole set is held in a Hazelcast map and delivered to the
     * Blotter in one fetch, so AG Grid filters and sorts it in the browser.
     */
    val bravoHzSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoHz",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true)
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    /**
     * Hazelcast-backed with a per-DTO population override of lazy: its map is filled by the first fetch whatever the
     * global `maia.hazelcast-blotter.population` property says. Its Blotter has no page; it exists to exercise population modes.
     */
    val bravoHzLazySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoHzLazy",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true, population = HazelcastPopulationMode.LAZY)
        field("dtoStringFromBravo", "someString")
    }


    val bravoHzLazyBlotterDef = blotter(bravoHzLazySearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromBravo")
    }


    /**
     * Hazelcast-backed with a per-DTO population override of eager: its map is filled at start whatever the global
     * `maia.hazelcast-blotter.population` property says. Its Blotter has no page; it exists to exercise population modes.
     */
    val bravoHzEagerSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoHzEager",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true, population = HazelcastPopulationMode.EAGER)
        field("dtoStringFromBravo", "someString")
        field("someInt")
    }


    // someInt is on the Searchable DTO but not a column here, so the map must not store it (ADR-0008)
    val bravoHzEagerBlotterDef = blotter(bravoHzEagerSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromBravo")
    }


    /**
     * Hazelcast-backed with a deliberately small `maxRows` of 20: a set larger than that fails population with a
     * message naming this Searchable DTO and the limit, and the Blotter page shows that message instead of an empty
     * grid. It is LAZY so that a shared Bravo table that has grown past the limit fails only this Blotter's first
     * fetch, never application start (an EAGER failure aborts start).
     */
    val bravoHzCappedSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoHzCapped",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true, maxRows = 20, population = HazelcastPopulationMode.LAZY)
        field("dtoStringFromBravo", "someString")
    }


    val bravoHzCappedBlotterDef = blotter(bravoHzCappedSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromBravo")
    }


    val bravoHzCappedBlotterPageDef = blotterPage(bravoHzCappedBlotterDef)


    val bravoHzBlotterDef = blotter(bravoHzSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromBravo")
        columnFromDto("dtoIntFromBravo")
        columnFromDto("createdTimestamp")
    }


    val bravoHzBlotterPageDef = blotterPage(bravoHzBlotterDef)


    /**
     * Hazelcast-backed (ADR-0008) with a required Entity ref (`alpha`) and a path field through it
     * (`alpha.someString`), the same denormalized row as BravoEs (ADR-0007).
     */
    val bravoAlphaHzSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoAlphaHz",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true)
        field("alpha")
        field("dtoStringFromAlpha", "alpha.someString")
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    val bravoAlphaHzBlotterDef = blotter(bravoAlphaHzSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("alpha")
        columnFromDto("dtoStringFromAlpha")
        columnFromDto("dtoStringFromBravo")
        columnFromDto("dtoIntFromBravo")
        columnFromDto("createdTimestamp")
    }


    val bravoAlphaHzBlotterPageDef = blotterPage(bravoAlphaHzBlotterDef)


    /**
     * Hazelcast-backed with an authority: the fetch-all endpoint requires it.
     */
    val bravoHzSecuredSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoHzSecured",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true, authority = partySpec.writeAuthority)
        field("dtoStringFromBravo", "someString")
    }


    val bravoHzSecuredBlotterDef = blotter(bravoHzSecuredSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromBravo")
    }


    /**
     * Elasticsearch-enabled, with the `alpha` foreign key as the ONLY link to Alpha (no path through it), so the index
     * stays fresh only if the refresh-dependency model registers Alpha for the Entity ref field itself.
     */
    val bravoRefOnlyEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoRefOnlyEs",
        entityDef = bravoEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = true)
        field("alpha")
        field("dtoStringFromBravo", "someString")
    }


    val bravoRefOnlyEsBlotterDef = blotter(bravoRefOnlyEsSearchableDtoDef) {
        columnFromDto("alpha")
        columnFromDto("dtoStringFromBravo")
    }


    val bravoRefOnlyEsBlotterPageDef = blotterPage(bravoRefOnlyEsBlotterDef)


    /**
     * Vehicle for ES Blotter foreign keys that are not plain required refs: `alpha` is nullable and points at an
     * Entity with an Entity ref; `charlie` points at an Entity without an Entity ref (stays a uuid).
     */
    val deltaEntityDef = entity(
        "org.maiaframework.showcase.join",
        "Delta",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        foreignKey("alpha", alphaEntityDef) {
            fieldDisplayName("Alpha")
            nullable()
        }
        foreignKey("charlie", charlieEntityDef) {
            fieldDisplayName("Charlie")
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
        }
        crud {
            create {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val deltaEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "DeltaEs",
        entityDef = deltaEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = true)
        field("alpha")
        field("charlie")
        field("someString")
    }


    val deltaEsBlotterDef = blotter(deltaEsSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("alpha")
        columnFromDto("charlie")
        columnFromDto("someString")
    }


    val deltaEsBlotterPageDef = blotterPage(deltaEsBlotterDef)


    /** Hazelcast-backed counterpart of DeltaEs: a nullable ref (`alpha`) and a foreign key with no Entity ref (`charlie`). */
    val deltaHzSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "DeltaHz",
        entityDef = deltaEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        hazelcastEnabled(autoRefresh = true)
        field("alpha")
        field("charlie")
        field("someString")
    }


    val deltaHzBlotterDef = blotter(deltaHzSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("alpha")
        columnFromDto("charlie")
        columnFromDto("someString")
    }


    val deltaHzBlotterPageDef = blotterPage(deltaHzBlotterDef)


    val agGridFilterSampleEntityDef = entity(
        "org.maiaframework.showcase.filter_sample",
        "AgGridFilterSample",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("textRequired", FieldTypes.string) {
            fieldDisplayName("Text Required")
            lengthConstraint(max = 100)
        }
        field("textNullable", FieldTypes.string) {
            fieldDisplayName("Text Nullable")
            lengthConstraint(max = 100)
            nullable()
        }
        field("intRequired", FieldTypes.int) {
            fieldDisplayName("Int Required")
        }
        field("intNullable", FieldTypes.int) {
            fieldDisplayName("Int Nullable")
            nullable()
        }
        field("decimalRequired", FieldTypes.double) {
            fieldDisplayName("Decimal Required")
        }
        field("decimalNullable", FieldTypes.double) {
            fieldDisplayName("Decimal Nullable")
            nullable()
        }
        field("amountRequired", FieldTypes.bigDecimal) {
            fieldDisplayName("Amount Required")
        }
        field("amountNullable", FieldTypes.bigDecimal) {
            fieldDisplayName("Amount Nullable")
            nullable()
        }
        field("dateRequired", FieldTypes.localDate) {
            fieldDisplayName("Date Required")
        }
        field("dateNullable", FieldTypes.localDate) {
            fieldDisplayName("Date Nullable")
            nullable()
        }
        field("instantRequired", FieldTypes.instant) {
            fieldDisplayName("Instant Required")
        }
        field("instantNullable", FieldTypes.instant) {
            fieldDisplayName("Instant Nullable")
            nullable()
        }
        field("flagRequired", FieldTypes.boolean) {
            fieldDisplayName("Flag Required")
        }
        field("flagNullable", FieldTypes.boolean) {
            fieldDisplayName("Flag Nullable")
            nullable()
        }
        field("tags", fieldListOf(FieldTypes.string)) {
            fieldDisplayName("Tags")
        }
    }


    // PostgreSQL search entry point for the shared AG Grid filter-scenario harness.
    val agGridFilterSampleSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.filter_sample",
        "AgGridFilterSample",
        entityDef = agGridFilterSampleEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.AG_GRID
    ) {
        field("textRequired")
        field("textNullable")
        field("intRequired")
        field("intNullable")
        field("decimalRequired")
        field("decimalNullable")
        field("amountRequired")
        field("amountNullable")
        field("dateRequired")
        field("dateNullable")
        field("instantRequired")
        field("instantNullable")
        field("flagRequired")
        field("flagNullable")
        field("tags")
    }


    // Elasticsearch search entry point for the same harness, over the same entity.
    val agGridFilterSampleEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.filter_sample",
        "AgGridFilterSampleEs",
        entityDef = agGridFilterSampleEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = false)
        field("textRequired")
        field("textNullable")
        field("intRequired")
        field("intNullable")
        field("decimalRequired")
        field("decimalNullable")
        field("amountRequired")
        field("amountNullable")
        field("dateRequired")
        field("dateNullable")
        field("instantRequired")
        field("instantNullable")
        field("flagRequired")
        field("flagNullable")
        field("tags") { esMapping(EsDocMappingTypes.keyword) }
    }


    val agGridFilterSampleEsBlotterDef = blotter(agGridFilterSampleEsSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("textRequired")
        columnFromDto("textNullable")
        columnFromDto("intRequired")
        columnFromDto("intNullable")
        columnFromDto("decimalRequired")
        columnFromDto("decimalNullable")
        columnFromDto("amountRequired")
        columnFromDto("amountNullable")
        columnFromDto("dateRequired")
        columnFromDto("dateNullable")
        columnFromDto("instantRequired")
        columnFromDto("instantNullable")
        columnFromDto("flagRequired")
        columnFromDto("flagNullable")
        columnFromDto("tags")
    }


    val charlieSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "Charlie",
        entityDef = charlieEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("dtoStringFromCharlie", "someString")
        field("dtoIntFromCharlie", "someInt")
        field("dtoStringFromBravo", "bravo.someString")
        field("dtoIntFromBravo", "bravo.someInt")
        field("dtoStringFromAlpha", "bravo.alpha.someString")
        field("dtoIntFromAlpha", "bravo.alpha.someInt")
        field("createdTimestamp", "createdTimestamp")
    }


    /** ES-enabled DTO over Charlie whose `bravo.alpha` path ends in a foreign key to Alpha, an Entity with an Entity ref (ADR-0007). */
    val charlieEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "CharlieEs",
        entityDef = charlieEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = true)
        field("dtoStringFromCharlie", "someString")
        field("dtoStringFromBravo", "bravo.someString")
        field("alphaViaBravo", "bravo.alpha")
    }


    val charlieEsBlotterDef = blotter(charlieEsSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("dtoStringFromCharlie")
        columnFromDto("dtoStringFromBravo")
        columnFromDto("alphaViaBravo")
    }


    val charlieEsBlotterPageDef = blotterPage(charlieEsBlotterDef)


    val alphaAgGridEntityDef = entity(
        "org.maiaframework.showcase.join",
        "AlphaAgGrid",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        field("someInt", FieldTypes.int)
        field("someString", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
    }


    val bravoAgGridEntityDef = entity(
        "org.maiaframework.showcase.join",
        "BravoAgGrid",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        foreignKey("alpha", alphaAgGridEntityDef)
        field("someInt", FieldTypes.int)
        field("someString", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
    }


    val charlieAgGridEntityDef = entity(
        "org.maiaframework.showcase.join",
        "CharlieAgGrid",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        foreignKey("bravo", bravoAgGridEntityDef) {
            fieldDisplayName("Bravo")
            editableByUser()
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val bravoAgGridSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoAgGrid",
        entityDef = bravoAgGridEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.AG_GRID
    ) {
        field("dtoStringFromAlpha", "alpha.someString")
        field("dtoIntFromAlpha", "alpha.someInt")
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    val charlieAgGridSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "CharlieAgGrid",
        entityDef = charlieAgGridEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("dtoStringFromCharlie", "someString")
        field("dtoIntFromCharlie", "someInt")
        field("dtoStringFromBravo", "bravo.someString")
        field("dtoIntFromBravo", "bravo.someInt")
        field("dtoStringFromAlpha", "bravo.alpha.someString")
        field("dtoIntFromAlpha", "bravo.alpha.someInt")
        field("createdTimestamp", "createdTimestamp")
    }


    val charlieBlotterDef = blotter(charlieSearchableDtoDef) {
        columnFromDto(dtoFieldName = "tableStringFromCharlie", fieldPathInSourceData = "dtoStringFromCharlie")
        columnFromDto(dtoFieldName = "tableStringFromBravo", fieldPathInSourceData = "dtoStringFromBravo")
        columnFromDto(dtoFieldName = "tableStringFromAlpha", fieldPathInSourceData = "dtoStringFromAlpha")
        columnFromDto(dtoFieldName = "createdTimestamp", fieldPathInSourceData = "createdTimestamp")
    }


    val alphaWithHistoryEntityDef = entity(
        "org.maiaframework.showcase.join",
        "AlphaWithHistory",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val alphaWithHistoryTypeaheadDef = typeahead(
        "org.maiaframework.showcase.join",
        "AlphaWithHistory",
        alphaWithHistoryEntityDef,
        sortFieldName = "someString",
        searchTermFieldName = "someString",
        indexVersion = 1
    ) {
        idFieldFromEntity(
            dtoFieldName = "id",
            entityFieldName = "id",
            esDocMappingType = EsDocMappingTypes.keyword
        )
        fieldFromEntity(
            dtoFieldName = "someString",
            entityFieldName = "someString",
            esDocMappingType = EsDocMappingTypes.searchAsYouType
        )
    }


    val alphaWithHistoryViewPageDef = entityViewPage(alphaWithHistoryEntityDef)


    val alphaWithHistoryEditPageDef = entityEditPage(alphaWithHistoryEntityDef)


    val alphaWithHistorySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "AlphaWithHistory",
        entityDef = alphaWithHistoryEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("someString")
        field("someInt")
        field("createdTimestamp")
    }


    val alphaWithHistoryBlotterDef = blotter(
        alphaWithHistorySearchableDtoDef,
        entityViewPageDef = alphaWithHistoryViewPageDef,
        entityEditPageDef = alphaWithHistoryEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto(fieldPathInSourceData = "someString")
        columnFromDto(fieldPathInSourceData = "someInt")
        columnFromDto(fieldPathInSourceData = "createdTimestamp")
        deleteActionColumn()
    }


    val alphaWithHistoryBlotterPageDef = blotterPage(alphaWithHistoryBlotterDef)


    val bravoWithHistoryEntityDef = entity(
        "org.maiaframework.showcase.join",
        "BravoWithHistory",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        foreignKey("alpha", alphaWithHistoryEntityDef) {
            fieldDisplayName("Alpha")
            editableByUser()
            typeaheadField(alphaWithHistoryTypeaheadDef)
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val bravoWithHistoryViewPageDef = entityViewPage(bravoWithHistoryEntityDef)


    val bravoWithHistoryEditPageDef = entityEditPage(bravoWithHistoryEntityDef)


    val bravoWithHistorySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.join",
        "BravoWithHistory",
        entityDef = bravoWithHistoryEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE,
        searchModelType = SearchModelType.MAIA
    ) {
        field("dtoStringFromAlpha", "alpha.someString")
        field("dtoIntFromAlpha", "alpha.someInt")
        field("dtoStringFromBravo", "someString")
        field("dtoIntFromBravo", "someInt")
        field("createdTimestamp")
    }


    val bravoWithHistoryBlotterDef = blotter(
        bravoWithHistorySearchableDtoDef,
        entityViewPageDef = bravoWithHistoryViewPageDef,
        entityEditPageDef = bravoWithHistoryEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto(dtoFieldName = "tableStringFromAlpha", fieldPathInSourceData = "dtoStringFromAlpha")
        columnFromDto(dtoFieldName = "tableStringFromBravo", fieldPathInSourceData = "dtoStringFromBravo")
        columnFromDto(dtoFieldName = "createdTimestamp", fieldPathInSourceData = "createdTimestamp")
        deleteActionColumn()
    }


    val bravoWithHistoryBlotterPageDef = blotterPage(bravoWithHistoryBlotterDef)


    val leftManyEntityDef = entity(
        "org.maiaframework.showcase.many_to_many",
        "LeftMany",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString")
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        field_lastModifiedTimestamp()
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val leftManyTypeaheadDef = typeahead(
        "org.maiaframework.showcase.many_to_many",
        "LeftMany",
        leftManyEntityDef,
        sortFieldName = "someString",
        searchTermFieldName = "someString",
        indexVersion = 1
    ) {
        idFieldFromEntity(
            dtoFieldName = "id",
            entityFieldName = "id",
            esDocMappingType = EsDocMappingTypes.keyword
        )
        fieldFromEntity(
            dtoFieldName = "someString",
            entityFieldName = "someString",
            esDocMappingType = EsDocMappingTypes.searchAsYouType
        )
    }


    val rightManyEntityDef = entity(
        "org.maiaframework.showcase.many_to_many",
        "RightMany",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("someString", shortcodeFieldName = "someInt")
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            editableByUser()
        }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            editableByUser()
            lengthConstraint(max = 100)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {  }
            }
            update {
                api {  }
            }
            delete {
                api {  }
            }
        }
    }


    val leftToRightSimpleEntityDef = simpleManyToManyEntity(
        "org.maiaframework.showcase.many_to_many",
        "LeftToRightSimple",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "leftSimple",
            displayName = "Left Simple",
            leftManyEntityDef,
            IsEditableByUser.TRUE
        ),
        rightEntity = ReferencedEntity(
            fieldName = "rightSimple",
            displayName = "Right Simple",
            rightManyEntityDef,
            IsEditableByUser.TRUE
        )
    ) {
        description("A simple many-to-many join between two entities. No effective date range. No version history.")
    }


    val leftToRightSimpleSearchableDtoDef = searchableDto(
        entityDef = leftToRightSimpleEntityDef.entityDef,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("leftId", "leftSimple.id")
        field("rightId", "rightSimple.id")
        field("leftSomeString", "leftSimple.someString")
        field("leftSomeInt", "leftSimple.someInt")
        field("rightSomeString", "rightSimple.someString")
        field("rightSomeInt", "rightSimple.someInt")
    }


    val leftToRightSimpleBlotterDef = blotter(
        leftToRightSimpleSearchableDtoDef
    ) {
        columnFromDto("leftSomeString")
        columnFromDto("leftSomeInt")
        columnFromDto("rightSomeString")
        columnFromDto("rightSomeInt")
    }


    val leftToRightSimpleBlotterPageDef = blotterPage(leftToRightSimpleBlotterDef)


    val leftToRightSystemManagedEffectiveRangeEntityDef = simpleManyToManyEntity(
        "org.maiaframework.showcase.many_to_many",
        "LeftToRightSystemEffective",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "leftSystemEffective",
            displayName = "Left System Effective",
            leftManyEntityDef,
            IsEditableByUser.TRUE
        ),
        rightEntity = ReferencedEntity(
            fieldName = "rightSystemEffective",
            displayName = "Right System Effective",
            rightManyEntityDef,
            IsEditableByUser.TRUE
        )
    ) {
        description("A simple many-to-many join between two entities, with a system-managed effective date range.")
        effectiveRange(managedBy = EffectiveRangeManagedBy.SYSTEM)
    }


    val leftToRightSystemManagedSingleEffectiveRangeEntityDef = simpleManyToManyEntity(
        "org.maiaframework.showcase.many_to_many",
        "LeftToRightSystemSingleEffective",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "leftSystemSingleEffective",
            displayName = "Left System Single Effective",
            leftManyEntityDef,
            IsEditableByUser.TRUE,
            indexName = "l2r_sys_single_effective_left_idx"
        ),
        rightEntity = ReferencedEntity(
            fieldName = "rightSystemSingleEffective",
            displayName = "Right System Single Effective",
            rightManyEntityDef,
            IsEditableByUser.TRUE,
            indexName = "l2r_sys_single_effective_right_idx"
        )
    ) {
        description("A simple many-to-many join between two entities, with a system-managed effective date range.")
        effectiveRange(managedBy = EffectiveRangeManagedBy.SYSTEM, hasSingleEffectiveRecord = HasSingleEffectiveRecord.TRUE)
    }


    val leftToRightUserManagedEffectiveRangeEntityDef = simpleManyToManyEntity(
        "org.maiaframework.showcase.many_to_many",
        "LeftToRightUserEffective",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "leftUserEffective",
            displayName = "Left User Effective",
            leftManyEntityDef,
            IsEditableByUser.TRUE
        ),
        rightEntity = ReferencedEntity(
            fieldName = "rightUserEffective",
            displayName = "Right User Effective",
            rightManyEntityDef,
            IsEditableByUser.TRUE
        )
    ) {
        description("A simple many-to-many join between two entities, with a user-managed effective date range.")
        effectiveRange(managedBy = EffectiveRangeManagedBy.USER)
    }


    val leftToRightComplexEntityDef = manyToManyEntity(
        "org.maiaframework.showcase.many_to_many",
        "LeftToRightComplex",
        withEntityValidator = WithEntityValidator.TRUE,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "left",
            displayName = "Left",
            leftManyEntityDef,
            IsEditableByUser.TRUE
        ),
        rightEntity = ReferencedEntity(
            fieldName = "right",
            displayName = "Right",
            rightManyEntityDef,
            IsEditableByUser.TRUE
        )
    ) {
        withEffectiveTimestamps(hasSingleEffectiveRecord = false)
        field("someIntOnComplex", FieldTypes.int) {
            fieldDisplayName("Some Int On Complex")
            editableByUser()
        }
        field_lastModifiedTimestamp()
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {  }
            }
            update {
                api {  }
            }
            delete {
                api {  }
            }
        }
    }


    val leftToRightComplexViewPageDef = entityViewPage(leftToRightComplexEntityDef.entityDef)


    val leftToRightComplexEditPageDef = entityEditPage(leftToRightComplexEntityDef.entityDef)


    val leftManyTimelineBlotterDef = timelineBlotter(
        entityDef = leftManyEntityDef,
        joinDefs = listOf(leftToRightSystemManagedEffectiveRangeEntityDef, leftToRightComplexEntityDef),
    ) {
        joinDisplayField(
            joinDef = leftToRightSystemManagedEffectiveRangeEntityDef,
            fromEntityDef = rightManyEntityDef,
            fieldName = "someString"
        )
        joinDisplayField(
            joinDef = leftToRightComplexEntityDef,
            fromEntityDef = rightManyEntityDef,
            fieldName = "someString"
        )
    }


    val rightManyTypeaheadDef = typeahead(
        "org.maiaframework.showcase.many_to_many",
        "RightMany",
        rightManyEntityDef,
        sortFieldName = "someString",
        searchTermFieldName = "someString",
        indexVersion = 1
    ) {
        idFieldFromEntity(
            dtoFieldName = "id",
            entityFieldName = "id",
            esDocMappingType = EsDocMappingTypes.keyword
        )
        fieldFromEntity(
            dtoFieldName = "someString",
            entityFieldName = "someString",
            esDocMappingType = EsDocMappingTypes.searchAsYouType
        )
    }


    val rightManyViewPageDef = entityViewPage(rightManyEntityDef)


    val rightManyCreatePageDef = entityCreatePage(rightManyEntityDef)


    val rightManyEditPageDef = entityEditPage(rightManyEntityDef)


    val rightManySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.many_to_many",
        "RightMany",
        entityDef = rightManyEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE
    ) {
        field("createdTimestamp")
        field("someIntFromLeft", "someInt")
        field("someStringFromLeft", "someString")
        manyToManyField("leftEntities", leftToRightComplexEntityDef)
    }


    val rightManyBlotterDef = blotter(
        rightManySearchableDtoDef,
        entityCreatePageDef = rightManyCreatePageDef,
        entityViewPageDef = rightManyViewPageDef,
        entityEditPageDef = rightManyEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("someStringFromLeft", "someString") { header("Some String From Left") }
        columnFromDto("someIntFromLeft", "someInt") { header("Some Int From Left") }
        columnFromDto("leftEntities") { header("Left Entities") }
        deleteActionColumn()
    }


    val rightManyBlotterPageDef = blotterPage(rightManyBlotterDef)


    val leftManyViewPageDef = entityViewPage(leftManyEntityDef) {
        manyToManyField("rightSimpleEntities", leftToRightSimpleEntityDef)
        manyToManyField("rightEntities", leftToRightComplexEntityDef)
    }


    val leftManyCreatePageDef = entityCreatePage(leftManyEntityDef)


    val leftManyEditPageDef = entityEditPage(leftManyEntityDef)


    val leftManySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.many_to_many",
        "LeftMany",
        entityDef = leftManyEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE
    ) {
        field("createdTimestamp")
        field("someIntFromLeft", "someInt")
        field("someStringFromLeft", "someString")
        manyToManyField("rightSimpleEntities", leftToRightSimpleEntityDef)
        manyToManyField("rightEntities", leftToRightComplexEntityDef)
    }


    val leftManyBlotterDef = blotter(
        leftManySearchableDtoDef,
        entityCreatePageDef = leftManyCreatePageDef,
        entityViewPageDef = leftManyViewPageDef,
        entityEditPageDef = leftManyEditPageDef,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("someStringFromLeft", "someString") { header("Some String From Left") }
        columnFromDto("someIntFromLeft", "someInt") { header("Some Int From Left") }
        columnFromDto("rightSimpleEntities") { header("Right Simple Entities") }
        columnFromDto("rightEntities") { header("Right Entities") }
        deleteActionColumn()
    }


    val leftManyBlotterPageDef = blotterPage(leftManyBlotterDef)


    val leftToRightComplexSearchableDtoDef = searchableDto(
        entityDef = leftToRightComplexEntityDef.entityDef,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someIntOnComplex")
        field("leftId", "left.id")
        field("rightId", "right.id")
        field("leftSomeString", "left.someString")
        field("leftSomeInt", "left.someInt")
        field("rightSomeString", "right.someString")
        field("rightSomeInt", "right.someInt")
        field("effectiveFrom")
        field("effectiveTo")
    }


    val leftToRightComplexBlotterDef = blotter(
        leftToRightComplexSearchableDtoDef,
        entityViewPageDef = leftToRightComplexViewPageDef,
        entityEditPageDef = leftToRightComplexEditPageDef
    ) {
        columnFromDto("someIntOnComplex")
        columnFromDto("leftSomeString")
        columnFromDto("leftSomeInt")
        columnFromDto("rightSomeString")
        columnFromDto("rightSomeInt")
        columnFromDto("effectiveFrom")
        columnFromDto("effectiveTo")
    }


    val leftToRightComplexBlotterPageDef = blotterPage(leftToRightComplexBlotterDef)


    val leftNotMappedToRightSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.many_to_many",
        "LeftNotMappedToRight",
        entityDef = leftManyEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE
    ) {
        manyToManyJoin(leftToRightComplexEntityDef, joinType = JoinType.LEFT_OUTER)
        field("createdTimestamp", "createdTimestamp")
        field("someIntFromLeft", "someInt")
        field("someStringFromLeft", "someString")
    }


    val leftManyEsSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.many_to_many",
        "LeftManyEs",
        entityDef = leftManyEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
    ) {
        elasticsearchEnabled(version = 1, autoRefresh = true)
        field("someStringFromLeft", "someString")
        field("someIntFromLeft", "someInt")
        manyToManyField("rightEntities", leftToRightComplexEntityDef)
    }


    val leftManyEsBlotterDef = blotter(leftManyEsSearchableDtoDef) {
        columnFromDto("id")
        columnFromDto("someStringFromLeft")
        columnFromDto("someIntFromLeft")
        columnFromDto("rightEntities") { header("Right Entities") }
    }


    val leftManyEsBlotterPageDef = blotterPage(leftManyEsBlotterDef)


    val unmodifiableEntityDef = entity(
        "org.maiaframework.showcase.unmodifiable",
        "Unmodifiable",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someUniqueInt", FieldTypes.int) { unique() }
    }


    val compositePrimaryKeyEntityDef = entity(
        "org.maiaframework.showcase.composite_pk",
        "CompositePrimaryKey",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        cacheable {  }
        field("someString", FieldTypes.string) {
            fieldDisplayName("Some String")
            primaryKey()
            lengthConstraint(max = 100)
        }
        field("someInt", FieldTypes.int) {
            fieldDisplayName("Some Int")
            primaryKey()
        }
        field("someModifiableString", FieldTypes.string) {
            fieldDisplayName("Some Modifiable String")
            lengthConstraint(max = 100)
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val compositePrimaryKeyCreatePageDef = entityCreatePage(compositePrimaryKeyEntityDef)


    val compositePrimaryKeyViewPageDef = entityViewPage(compositePrimaryKeyEntityDef)


    val compositePrimaryKeyEditPageDef = entityEditPage(compositePrimaryKeyEntityDef)


    val compositePrimaryKeySearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.composite_pk",
        "CompositePrimaryKey",
        entityDef = compositePrimaryKeyEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("someString")
        field("someInt")
        field("someModifiableString")
        field("version")
        field("createdTimestamp")
    }


    val compositePrimaryKeyBlotterDef = blotter(
        compositePrimaryKeySearchableDtoDef,
        entityCreatePageDef = compositePrimaryKeyCreatePageDef,
        entityViewPageDef = compositePrimaryKeyViewPageDef,
        entityEditPageDef = compositePrimaryKeyEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("someString")
        columnFromDto("someInt")
        columnFromDto("someModifiableString")
        columnFromDto("version")
        columnFromDto("createdTimestamp")
        deleteActionColumn()
    }


    val compositePrimaryKeyBlotterPageDef = blotterPage(compositePrimaryKeyBlotterDef)


    val nonSurrogatePrimaryKeyEntityDef = entity(
        "org.maiaframework.showcase.non_surrogate_pk",
        "NonSurrogatePrimaryKey",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("someString", someStringValueClassDef) {
            primaryKey()
            lengthConstraint(max = 100)
        }
        field("someModifiableString", FieldTypes.string) {
            lengthConstraint(max = 100)
            modifiableBySystem()
        }

    }


    val nonSurrogateIdPrimaryKeyEntityDef = entity(
        "org.maiaframework.showcase.non_surrogate_pk",
        "NonSurrogateIdPrimaryKey",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("id", someStringValueClassDef) {
            primaryKey()
            lengthConstraint(max = 100)
        }
        field("someModifiableString", FieldTypes.string) {
            lengthConstraint(max = 100)
            modifiableBySystem()
        }

    }


    /*
     * Fixture family for Entity validators. Only ValidationSample opts in.
     */

    val validationRefEntityDef = entity(
        "org.maiaframework.showcase.validation",
        "ValidationRef",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("name")
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            lengthConstraint(max = 100)
        }
    }


    val selfReferenceSampleEntityDef = entity(
        "org.maiaframework.showcase.self_reference",
        "SelfReferenceSample",
        recordVersionHistory = true,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("name")
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        foreignKeySelfReference("within") {
            fieldDisplayName("Within")
            editableByUser()
        }
        foreignKeySelfReference("replaces") {
            fieldDisplayName("Replaces")
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val validationBaseEntityDef = entity(
        "org.maiaframework.showcase.validation",
        "ValidationBase",
        recordVersionHistory = false
    ) {
        isAbstract = true
        field("baseName", FieldTypes.string) {
            fieldDisplayName("Base Name")
            editableByUser()
            lengthConstraint(min = 2, max = 20)
        }
        field("baseCode", FieldTypes.string) {
            fieldDisplayName("Base Code")
            editableByUser()
            nullable()
            lengthConstraint(max = 10)
        }
    }


    val validationSampleEntityDef = entity(
        "org.maiaframework.showcase.validation",
        "ValidationSample",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(validationBaseEntityDef)
        typeDiscriminator("SAMPLE")
        foreignKey("ref", validationRefEntityDef) {
            fieldDisplayName("Ref")
            modifiableBySystem()
        }
        foreignKey("optionalRef", validationRefEntityDef) {
            fieldDisplayName("Optional Ref")
            nullable()
            editableByUser()
        }
        field("requiredNote", FieldTypes.string) {
            fieldDisplayName("Required Note")
            editableByUser()
            nullable()
            notNullConstraint()
        }
        field("optionalNote", FieldTypes.string) {
            fieldDisplayName("Optional Note")
            editableByUser()
            nullable()
        }
        field("notBlankText", FieldTypes.string) {
            fieldDisplayName("Not Blank Text")
            editableByUser()
        }
        field("notBlankTextNullable", FieldTypes.string) {
            fieldDisplayName("Not Blank Text Nullable")
            editableByUser()
            nullable()
            notBlankConstraint()
        }
        field("notEmptyText", FieldTypes.string) {
            fieldDisplayName("Not Empty Text")
            editableByUser()
            notEmptyConstraint()
        }
        field("notEmptyTextNullable", FieldTypes.string) {
            fieldDisplayName("Not Empty Text Nullable")
            editableByUser()
            nullable()
            notEmptyConstraint()
        }
        field("lengthText", FieldTypes.string) {
            fieldDisplayName("Length Text")
            editableByUser()
            lengthConstraint(min = 3, max = 8)
        }
        field("lengthTextNullable", FieldTypes.string) {
            fieldDisplayName("Length Text Nullable")
            editableByUser()
            nullable()
            lengthConstraint(min = 3, max = 8)
        }
        field("minCount", FieldTypes.int) {
            fieldDisplayName("Min Count")
            editableByUser()
            minConstraint(1)
        }
        field("minCountNullable", FieldTypes.int) {
            fieldDisplayName("Min Count Nullable")
            editableByUser()
            nullable()
            minConstraint(1)
        }
        field("maxCount", FieldTypes.long) {
            fieldDisplayName("Max Count")
            editableByUser()
            maxConstraint(100)
        }
        field("maxCountNullable", FieldTypes.long) {
            fieldDisplayName("Max Count Nullable")
            editableByUser()
            nullable()
            maxConstraint(100)
        }
        field("email", FieldTypes.string) {
            fieldDisplayName("Email")
            editableByUser()
            withEmailConstraint()
        }
        field("emailNullable", FieldTypes.string) {
            fieldDisplayName("Email Nullable")
            editableByUser()
            nullable()
            withEmailConstraint()
        }
        field("website", FieldTypes.string) {
            fieldDisplayName("Website")
            editableByUser()
            withUrlConstraint()
        }
        field("websiteNullable", FieldTypes.string) {
            fieldDisplayName("Website Nullable")
            editableByUser()
            nullable()
            withUrlConstraint()
        }
        field("sampleEnum", someEnumDef) {
            fieldDisplayName("Sample Enum")
            editableByUser()
        }
        field("sampleEnumNullable", someEnumDef) {
            fieldDisplayName("Sample Enum Nullable")
            editableByUser()
            nullable()
        }
        // Conditional presence rules: the optional note is present exactly when the nullable enum above is not OK.
        requiredUnless("optionalNote", "sampleEnumNullable", "OK")
        forbiddenWhen("optionalNote", "sampleEnumNullable", "OK")
        field("samplePeriod", FieldTypes.period) {
            fieldDisplayName("Sample Period")
            editableByUser()
        }
        field("samplePeriodNullable", FieldTypes.period) {
            fieldDisplayName("Sample Period Nullable")
            editableByUser()
            nullable()
        }
        field("uniqueCode", FieldTypes.string) {
            fieldDisplayName("Unique Code")
            editableByUser()
            unique(withExistsEndpoint = true)
            lengthConstraint(max = 50)
        }
        field("groupCode", FieldTypes.string) {
            fieldDisplayName("Group Code")
            editableByUser()
            lengthConstraint(max = 50)
        }
        field("itemCode", FieldTypes.string) {
            fieldDisplayName("Item Code")
            editableByUser()
            lengthConstraint(max = 50)
        }
        index {
            unique()
            withFieldAscending("groupCode")
            withFieldAscending("itemCode")
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }




    /**
     * An opted-in Entity with a composite primary key, to prove the unique lookup excludes a whole composite key.
     */
    val validationCompositeEntityDef = entity(
        "org.maiaframework.showcase.validation",
        "ValidationComposite",
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("keyPart", FieldTypes.string) {
            fieldDisplayName("Key Part")
            primaryKey()
            lengthConstraint(max = 50)
        }
        field("keyNumber", FieldTypes.int) {
            fieldDisplayName("Key Number")
            primaryKey()
        }
        field("uniqueCode", FieldTypes.string) {
            fieldDisplayName("Unique Code")
            editableByUser()
            unique(withExistsEndpoint = true)
            lengthConstraint(max = 50)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    /**
     * Unique Database Indexes over lowercased fields, so that Postgres rejects values differing only in case. The
     * first declares its columns in an order unlike the Entity's field order. The plain Database Index on `code` must survive
     * beside the lowercased one on the same column.
     */
    val lowercasedIndexSampleEntityDef = entity(
        "org.maiaframework.showcase.lowercased_index",
        "LowercasedIndexSample",
        deletable = Deletable.TRUE
    ) {
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            lengthConstraint(max = 50)
        }
        field("category", FieldTypes.string) {
            fieldDisplayName("Category")
            lengthConstraint(max = 50)
        }
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 50)
        }
        index {
            unique()
            indexName("lowercased_index_sample_category_name_key")
            withFieldAscending("category")
            withFieldLowercased("name")
        }
        index {
            unique()
            indexName("lowercased_index_sample_code_key")
            withFieldLowercased("code")
        }
        index {
            withFieldAscending("code")
        }
    }


    /** An abstract root with a unique field, whose root DAO cannot upsert: only the subclass DAOs can. */
    val upsertModifiableBaseEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertModifiableBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            unique()
            lengthConstraint(max = 50)
        }
        field("label", FieldTypes.string) {
            fieldDisplayName("Label")
            editableByUser()
            lengthConstraint(max = 50)
        }
    }


    /**
     * Also a Selectable Entity that is not abstract and has a subtype, whose records are in its list too. Neither
     * declares any CRUD operation, so every change to them is made by code that calls the generated CrudServices.
     */
    val upsertModifiableSubEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertModifiableSub",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(upsertModifiableBaseEntityDef)
        typeDiscriminator("SUB")
        refDtoFieldNames("label")
        selectable()
        field("note", FieldTypes.string) {
            fieldDisplayName("Note")
            lengthConstraint(max = 50)
        }
        crud {}
    }


    val upsertFixedBaseEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertFixedBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            unique()
            lengthConstraint(max = 50)
        }
    }


    val upsertFixedSubEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertFixedSub",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(upsertFixedBaseEntityDef)
        typeDiscriminator("SUB")
        field("note", FieldTypes.string) {
            fieldDisplayName("Note")
            lengthConstraint(max = 50)
        }
    }


    val upsertModifiableLeafEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertModifiableLeaf",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(upsertModifiableSubEntityDef)
        typeDiscriminator("LEAF")
        field("extra", FieldTypes.string) {
            fieldDisplayName("Extra")
            lengthConstraint(max = 50)
        }
        crud {}
    }


    val upsertFixedLeafEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "UpsertFixedLeaf",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(upsertFixedSubEntityDef)
        typeDiscriminator("LEAF")
        field("extra", FieldTypes.string) {
            fieldDisplayName("Extra")
            lengthConstraint(max = 50)
        }
    }


    /** Hierarchies with a natural primary key, which does not include the type discriminator. */
    val naturalKeyModifiableBaseEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyModifiableBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            primaryKey()
            lengthConstraint(max = 50)
        }
        field("label", FieldTypes.string) {
            fieldDisplayName("Label")
            editableByUser()
            lengthConstraint(max = 50)
        }
    }


    val naturalKeyModifiableOneEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyModifiableOne",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(naturalKeyModifiableBaseEntityDef)
        typeDiscriminator("ONE")
    }


    val naturalKeyModifiableTwoEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyModifiableTwo",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(naturalKeyModifiableBaseEntityDef)
        typeDiscriminator("TWO")
    }


    val naturalKeyFixedBaseEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyFixedBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            primaryKey()
            lengthConstraint(max = 50)
        }
    }


    val naturalKeyFixedOneEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyFixedOne",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(naturalKeyFixedBaseEntityDef)
        typeDiscriminator("ONE")
    }


    val naturalKeyFixedTwoEntityDef = entity(
        "org.maiaframework.showcase.upsert_hierarchy",
        "NaturalKeyFixedTwo",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE
    ) {
        superclass(naturalKeyFixedBaseEntityDef)
        typeDiscriminator("TWO")
    }


    val lowercasedIndexBaseEntityDef = entity(
        "org.maiaframework.showcase.lowercased_index",
        "LowercasedIndexBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        isAbstract = true
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            lengthConstraint(max = 50)
        }
    }


    /** A lowercased Database Index in a subclass hierarchy: like a plain Database Index, it also covers the type discriminator. */
    val lowercasedIndexSubEntityDef = entity(
        "org.maiaframework.showcase.lowercased_index",
        "LowercasedIndexSub",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(lowercasedIndexBaseEntityDef)
        typeDiscriminator("SUB")
        index {
            unique()
            indexName("lowercased_index_sub_name_key")
            withFieldLowercased("name")
        }
    }


    /**
     * A hierarchy whose subtypes link to one another. Regions and cities share a foreign key to a country, and a city may
     * also link to a region. These are not Self-references: each names one subtype, although all are stored in one table.
     * The unique Database Indexes on the shared fields cover only their own subtype, so two cities of a country may have the
     * same name although two regions may not. The cities must then be in different regions, and having no region counts as one.
     */
    val subtypeLinkPlaceEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkPlace",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        isAbstract = true
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 50)
        }
    }


    val subtypeLinkCountryEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkCountry",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(subtypeLinkPlaceEntityDef)
        typeDiscriminator("COUNTRY")
        refDtoFieldNames("name")
        selectable()
        index {
            indexName("subtype_link_country_name_key")
            unique()
            withExistsEndpoint()
            withFieldAscending("name")
            whereOwnSubtype()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    /** A split Selectable Entity, with an authority, and a low limit for each list so that a test can exceed it. */
    val subtypeLinkRegionEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkRegion",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(subtypeLinkPlaceEntityDef)
        typeDiscriminator("REGION")
        refDtoFieldNames("name")
        selectable(authority = partySpec.writeAuthority, maxRows = 5, by = "country")
        foreignKey("country", subtypeLinkCountryEntityDef) {
            fieldDisplayName("Country")
        }
        index {
            indexName("subtype_link_region_country_name_key")
            unique()
            withExistsEndpoint()
            withFieldAscending("country")
            withFieldLowercased("name")
            whereOwnSubtype()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val subtypeLinkCityEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkCity",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(subtypeLinkPlaceEntityDef)
        typeDiscriminator("CITY")
        refDtoFieldNames("name")
        foreignKey("country", subtypeLinkCountryEntityDef) {
            fieldDisplayName("Country")
        }
        foreignKey("region", subtypeLinkRegionEntityDef) {
            fieldDisplayName("Region")
            nullable()
            editableByUser()
        }
        sameReference("region", "country")
        index {
            indexName("subtype_link_city_country_region_name_key")
            unique()
            withExistsEndpoint()
            withFieldAscending("country")
            withFieldAscending("region")
            withFieldLowercased("name")
            whereOwnSubtype()
            nullsEqual()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    /** Its Region is a dependent select, which offers the Regions of the Country picked in the same form. */
    val subtypeLinkCityCreatePageDef = entityCreatePage(subtypeLinkCityEntityDef) {
        authority = partySpec.writeAuthority
    }


    val subtypeLinkCityViewPageDef = entityViewPage(subtypeLinkCityEntityDef)


    /** The Country is read-only here, so the Regions offered are those of the City's own Country. */
    val subtypeLinkCityEditPageDef = entityEditPage(subtypeLinkCityEntityDef) {
        authority = partySpec.writeAuthority
    }


    /** The nullable foreign keys that a Shared reference rule of a subtype uses, so that the rule inherits both. */
    val subtypeLinkSiteEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkSite",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(subtypeLinkPlaceEntityDef)
        isAbstract = true
        foreignKey("country", subtypeLinkCountryEntityDef) {
            fieldDisplayName("Country")
            nullable()
        }
        foreignKey("region", subtypeLinkRegionEntityDef) {
            fieldDisplayName("Region")
            nullable()
        }
    }


    /** A Shared reference rule on inherited foreign keys, of which the shared one may be null. */
    val subtypeLinkLandmarkEntityDef = entity(
        "org.maiaframework.showcase.subtype_link",
        "SubtypeLinkLandmark",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(subtypeLinkSiteEntityDef)
        typeDiscriminator("LANDMARK")
        sameReference("region", "country")
    }


    /**
     * Lowercased Database Indexes on a modifiable Entity, for upsert: `key` is not modifiable, so an upsert keeps its stored
     * casing, and `label` is, so an upsert replaces it. `alias` is nullable.
     */
    val lowercasedIndexEditableEntityDef = entity(
        "org.maiaframework.showcase.lowercased_index",
        "LowercasedIndexEditable",
        deletable = Deletable.TRUE
    ) {
        field("key", FieldTypes.string) {
            fieldDisplayName("Key")
            lengthConstraint(max = 50)
        }
        field("label", FieldTypes.string) {
            fieldDisplayName("Label")
            editableByUser()
            lengthConstraint(max = 50)
        }
        field("alias", FieldTypes.string) {
            fieldDisplayName("Alias")
            nullable()
            lengthConstraint(max = 50)
        }
        index {
            unique()
            indexName("lowercased_index_editable_key_key")
            withFieldLowercased("key")
        }
        index {
            unique()
            indexName("lowercased_index_editable_alias_key")
            withFieldLowercased("alias")
        }
    }


    /**
     * Lowercased Database Indexes with an Entity validator and exists endpoints, so that a user entering a value that differs
     * only in case is told so by the form and the API. The Database Index on `category` and `code` lowercases only `code`, and
     * `category` is nullable.
     */
    val lowercasedIndexCrudEntityDef = entity(
        "org.maiaframework.showcase.lowercased_index",
        "LowercasedIndexCrud",
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 50)
        }
        field("category", FieldTypes.string) {
            fieldDisplayName("Category")
            editableByUser()
            nullable()
            lengthConstraint(max = 50)
        }
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            editableByUser()
            lengthConstraint(max = 50)
        }
        index {
            unique()
            indexName("lowercased_index_crud_name_key")
            withFieldLowercased("name")
            withExistsEndpoint()
        }
        index {
            unique()
            indexName("lowercased_index_crud_category_code_key")
            withFieldAscending("category")
            withFieldLowercased("code")
            withExistsEndpoint()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    val lowercasedIndexCrudEditPageDef = entityEditPage(lowercasedIndexCrudEntityDef) {
        authority = partySpec.writeAuthority
    }


    val lowercasedIndexCrudCreatePageDef = entityCreatePage(lowercasedIndexCrudEntityDef) {
        authority = partySpec.writeAuthority
    }


    val partialIndexTypeEnumDef = enumDef("org.maiaframework.showcase.partial_index.PartialIndexType") {
        withTypescript(withEnumSelectionOptions = true)
        value("COUNTRY") {
            displayName = "Country"
            description = "A country"
        }
        value("CITY") {
            displayName = "City"
            description = "A city"
        }
        value("POSTAL_CODE") {
            displayName = "Postal Code"
            description = "A postal code"
        }
        value("REGION") {
            displayName = "Region"
            description = "A region, covered by no partial Database Index"
        }
    }


    /**
     * A unique Database Index that lowercases `name` and covers only cities and postal codes, beside a plain one, on
     * an Entity with a nullable Self-reference in the first of them.
     */
    val partialIndexBoundaryEntityDef = entity(
        "org.maiaframework.showcase.partial_index",
        "PartialIndexBoundary",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("name")
        foreignKeySelfReference("within") {
            fieldDisplayName("Within")
            editableByUser()
        }
        field("type", FieldTypes.enum(partialIndexTypeEnumDef)) {
            fieldDisplayName("Type")
            editableByUser()
        }
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 50)
        }
        field("shortcode", FieldTypes.string) {
            fieldDisplayName("Shortcode")
            editableByUser()
            lengthConstraint(max = 10)
        }
        index {
            unique()
            indexName("partial_index_boundary_typed_name_key")
            withFieldAscending("within")
            withFieldAscending("type")
            withFieldLowercased("name")
            whereFieldIn("type", "CITY", "POSTAL_CODE")
            withExistsEndpoint()
        }
        index {
            unique()
            withFieldAscending("type")
            withFieldAscending("shortcode")
        }
        // A single-field one, so that the create and edit forms have an async validator for it.
        index {
            unique()
            indexName("partial_index_boundary_country_key")
            withFieldAscending("type")
            whereFieldIn("type", "COUNTRY")
            withExistsEndpoint()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    val partialIndexBoundaryEditPageDef = entityEditPage(partialIndexBoundaryEntityDef) {
        authority = partySpec.writeAuthority
    }


    val partialIndexBoundaryCreatePageDef = entityCreatePage(partialIndexBoundaryEntityDef) {
        authority = partySpec.writeAuthority
    }


    /**
     * Unique Database Indexes whose lookups take the same parameter types: two on fields of one type, and a plain and a
     * lowercased one on the same field.
     */
    val uniqueLookupOverloadSampleEntityDef = entity(
        "org.maiaframework.showcase.unique_lookup",
        "UniqueLookupOverloadSample",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 50)
        }
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            lengthConstraint(max = 50)
        }
        index {
            unique()
            withFieldAscending("code")
        }
        index {
            unique()
            withFieldAscending("name")
        }
        index {
            unique()
            indexName("unique_lookup_overload_sample_lower_name_key")
            withFieldLowercased("name")
        }
    }


    /** A partial Database Index with no lowercased field, on an unmodifiable Entity. */
    val partialIndexSampleEntityDef = entity(
        "org.maiaframework.showcase.partial_index",
        "PartialIndexSample",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        field("key", FieldTypes.string) {
            fieldDisplayName("Key")
            lengthConstraint(max = 50)
        }
        field("type", FieldTypes.enum(partialIndexTypeEnumDef)) {
            fieldDisplayName("Type")
            nullable()
        }
        index {
            unique()
            indexName("partial_index_sample_key_type_key")
            withFieldAscending("key")
            withFieldAscending("type")
            whereFieldIn("type", "CITY")
        }
    }


    /**
     * Database Indexes that treat nulls as equal: over an enum with no other option, over a lowercased field, and over a
     * single field, of which only one row may lack a value.
     */
    val nullsEqualSampleEntityDef = entity(
        "org.maiaframework.showcase.nulls_equal_index",
        "NullsEqualSample",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 50)
        }
        field("type", FieldTypes.enum(partialIndexTypeEnumDef)) {
            fieldDisplayName("Type")
            nullable()
        }
        field("alias", FieldTypes.string) {
            fieldDisplayName("Alias")
            editableByUser()
            nullable()
            lengthConstraint(max = 50)
        }
        field("label", FieldTypes.string) {
            fieldDisplayName("Label")
            editableByUser()
            nullable()
            lengthConstraint(max = 50)
        }
        index {
            unique()
            indexName("nulls_equal_sample_code_type_key")
            withFieldAscending("code")
            withFieldAscending("type")
            withExistsEndpoint()
            nullsEqual()
        }
        index {
            unique()
            indexName("nulls_equal_sample_type_alias_key")
            withFieldAscending("type")
            withFieldLowercased("alias")
            withExistsEndpoint()
            nullsEqual()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    val nullsEqualSingleEntityDef = entity(
        "org.maiaframework.showcase.nulls_equal_index",
        "NullsEqualSingle",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("key", FieldTypes.string) {
            fieldDisplayName("Key")
            nullable()
            lengthConstraint(max = 50)
        }
        index {
            unique()
            indexName("nulls_equal_single_key_key")
            withFieldAscending("key")
            withExistsEndpoint()
            nullsEqual()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
        }
    }


    /** An unmodifiable hierarchy, where one subtype has a Database Index limited to its own rows that treats nulls as equal. */
    val nullsEqualFixedBaseEntityDef = entity(
        "org.maiaframework.showcase.nulls_equal_index",
        "NullsEqualFixedBase",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 50)
        }
        field("note", FieldTypes.string) {
            fieldDisplayName("Note")
            nullable()
            lengthConstraint(max = 50)
        }
    }


    val nullsEqualFixedOneEntityDef = entity(
        "org.maiaframework.showcase.nulls_equal_index",
        "NullsEqualFixedOne",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(nullsEqualFixedBaseEntityDef)
        typeDiscriminator("ONE")
        index {
            unique()
            indexName("nulls_equal_fixed_one_code_note_key")
            withFieldAscending("code")
            withFieldAscending("note")
            whereOwnSubtype()
            nullsEqual()
        }
    }


    val nullsEqualFixedTwoEntityDef = entity(
        "org.maiaframework.showcase.nulls_equal_index",
        "NullsEqualFixedTwo",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(nullsEqualFixedBaseEntityDef)
        typeDiscriminator("TWO")
    }


    /**
     * A hierarchy with an abstract Entity in the middle. That has no type discriminator of its own, so the lookups on its unique
     * Database Index must cover the rows of its two subtypes and leave out those of its sibling.
     */
    val abstractSubtypeRootEntityDef = entity(
        "org.maiaframework.showcase.abstract_subtype",
        "AbstractSubtypeRoot",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        isAbstract = true
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 50)
        }
    }


    val abstractSubtypeMiddleEntityDef = entity(
        "org.maiaframework.showcase.abstract_subtype",
        "AbstractSubtypeMiddle",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(abstractSubtypeRootEntityDef)
        isAbstract = true
        index {
            unique()
            withFieldAscending("code")
        }
    }


    val abstractSubtypeLeafOneEntityDef = entity(
        "org.maiaframework.showcase.abstract_subtype",
        "AbstractSubtypeLeafOne",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(abstractSubtypeMiddleEntityDef)
        typeDiscriminator("LEAF_ONE")
    }


    val abstractSubtypeLeafTwoEntityDef = entity(
        "org.maiaframework.showcase.abstract_subtype",
        "AbstractSubtypeLeafTwo",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(abstractSubtypeMiddleEntityDef)
        typeDiscriminator("LEAF_TWO")
    }


    val abstractSubtypeSiblingEntityDef = entity(
        "org.maiaframework.showcase.abstract_subtype",
        "AbstractSubtypeSibling",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        superclass(abstractSubtypeRootEntityDef)
        typeDiscriminator("SIBLING")
    }


    /**
     * A Selectable Entity with a shortcode, in a module that its select options URL leaves out. `SubtypeLinkCountry` is
     * another, which has no shortcode and is a subtype.
     */
    val selectableCountryEntityDef = entity(
        "org.maiaframework.showcase.selectable",
        "SelectableCountry",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        moduleName("ops")
        refDtoFieldNames("name", shortcodeFieldName = "code")
        selectable()
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            editableByUser()
            lengthConstraint(max = 3)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    /** A cacheable Entity with an Entity ref, whose ref is read through its cache. */
    val cachedCountryEntityDef = entity(
        "org.maiaframework.showcase.entity_ref",
        "CachedCountry",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        cacheable {  }
        refDtoFieldNames("name", shortcodeFieldName = "code")
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            lengthConstraint(max = 100)
        }
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            lengthConstraint(max = 3)
        }
    }


    /** A Selectable Entity whose list requires an authority, with a low limit so that a test can exceed it. */
    val selectableCurrencyEntityDef = entity(
        "org.maiaframework.showcase.selectable",
        "SelectableCurrency",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        moduleName("ops")
        refDtoFieldNames("name")
        selectable(authority = partySpec.writeAuthority, maxRows = 5)
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    /**
     * A split Selectable Entity whose splitting foreign key can be edited, so that a record can move to another list, and
     * which has a shortcode. Changing `note` alters no list. `SubtypeLinkRegion` is another, which has neither and is a subtype.
     */
    val selectableAirportEntityDef = entity(
        "org.maiaframework.showcase.selectable",
        "SelectableAirport",
        recordVersionHistory = false,
        deletable = Deletable.TRUE
    ) {
        moduleName("ops")
        refDtoFieldNames("name", shortcodeFieldName = "code")
        selectable(by = "country")
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("code", FieldTypes.string) {
            fieldDisplayName("Code")
            editableByUser()
            lengthConstraint(max = 3)
        }
        field("note", FieldTypes.string) {
            fieldDisplayName("Note")
            editableByUser()
            lengthConstraint(max = 100)
        }
        foreignKey("country", selectableCountryEntityDef) {
            fieldDisplayName("Country")
            editableByUser()
        }
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val tripTypeEnumDef = enumDef("org.maiaframework.showcase.selectable.TripType") {
        withTypescript(withEnumSelectionOptions = true)
        value("DIRECT") {
            displayName = "Direct"
            description = "Goes straight to the destination"
        }
        value("INDIRECT") {
            displayName = "Indirect"
            description = "May stop on the way"
        }
    }


    /**
     * Refers to a Selectable Entity in each way a form shows it: `origin` is required and read-only once created,
     * `destination` is required and `stopover` is optional, with a Conditional presence rule.
     */
    val countryTripEntityDef = entity(
        "org.maiaframework.showcase.selectable",
        "CountryTrip",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        field("tripType", tripTypeEnumDef) {
            fieldDisplayName("Trip Type")
            editableByUser()
        }
        foreignKey("origin", selectableCountryEntityDef) {
            fieldDisplayName("Origin")
        }
        foreignKey("destination", selectableCountryEntityDef) {
            fieldDisplayName("Destination")
            editableByUser()
        }
        foreignKey("stopover", selectableCountryEntityDef) {
            fieldDisplayName("Stopover")
            nullable()
            editableByUser()
        }
        forbiddenWhen("stopover", "tripType", "DIRECT")
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val countryTripCreatePageDef = entityCreatePage(countryTripEntityDef) {
        authority = partySpec.writeAuthority
    }


    val countryTripViewPageDef = entityViewPage(countryTripEntityDef)


    val countryTripEditPageDef = entityEditPage(countryTripEntityDef) {
        authority = partySpec.writeAuthority
    }


    /**
     * Refers to a split Selectable Entity in a way that `SubtypeLinkCity` does not: `airport` is required, and its source,
     * `country`, is optional and stays editable once created.
     */
    val airportVisitEntityDef = entity(
        "org.maiaframework.showcase.selectable",
        "AirportVisit",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
            lengthConstraint(max = 100)
        }
        foreignKey("country", selectableCountryEntityDef) {
            fieldDisplayName("Country")
            nullable()
            editableByUser()
        }
        foreignKey("airport", selectableAirportEntityDef) {
            fieldDisplayName("Airport")
            editableByUser()
        }
        sameReference("airport", "country")
        crud {
            authority(partySpec.writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
            delete {
                api {}
            }
        }
    }


    val airportVisitCreatePageDef = entityCreatePage(airportVisitEntityDef) {
        authority = partySpec.writeAuthority
    }


    val airportVisitViewPageDef = entityViewPage(airportVisitEntityDef)


    val airportVisitEditPageDef = entityEditPage(airportVisitEntityDef) {
        authority = partySpec.writeAuthority
    }


}

package org.maiaframework.showcase

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.ValueClassDefs
import org.maiaframework.gen.spec.definition.flags.AllowDeleteAll
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.WithGeneratedDto
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.FieldTypes

@Suppress("unused", "MemberVisibilityCanBePrivate")
class MaiaShowcasePartySpec : AbstractSpec(appKey = AppKey("maia_party"), defaultSchemaName = SchemaName("maia")) {


    val readAuthority = authority("READ") {
        description = "Grants read access."
    }


    val esWriteAuthority = authority("MAIA_ELASTICSEARCH_SYS_OPS_WRITE")


    val esReadAuthority = authority("MAIA_ELASTICSEARCH_SYS_OPS_READ")


    val jobWriteAuthority = authority("MAIA_JOB_WRITE")


    val jobReadAuthority = authority("MAIA_JOB_READ")


    val propsWriteAuthority = authority("MAIA_PROPS_WRITE")


    val propsReadAuthority = authority("MAIA_PROPS_READ")


    val togglesWriteAuthority = authority("MAIA_TOGGLES_WRITE")


    val togglesReadAuthority = authority("MAIA_TOGGLES_READ")


    val writeAuthority = authority("WRITE") {
        description = "Grants write access."
    }


    val firstNameStringTypeDef = stringType("org.maiaframework.domain.party", "FirstName") {
        provided()
    }


    val lastNameStringTypeDef = stringType("org.maiaframework.domain.party", "LastName") {
        provided()
    }


    val someProvidedStringTypeDef = stringType("org.maiaframework.showcase.types.SomeProvidedStringType") {
        provided()
    }


    val emailAddressStringType = stringType("org.maiaframework.domain.contact", "EmailAddress") {
        provided()
    }


    val ipAddressStringType = stringType("org.maiaframework.domain.net", "IpAddress") {
        provided()
    }


    val orgRoleKeyStringType = stringType("la.org", "OrgRoleKey")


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


    val emailAddressPurposeEnumDef = enumDef("org.maiaframework.domain.contact.EmailAddressPurpose") {
        provided()
        withTypescript(withEnumSelectionOptions = true)
    }


    val someDataClass = dataClass(
        "org.maiaframework.showcase.dataclasses",
        "SomeDataClass"
    ) {
        field("someStringField", FieldTypes.string)
        field("someOptionalBooleanField", FieldTypes.boolean).nullable()
    }


    val simpleResponseDto = simpleResponseDto("org.maiaframework.showcase.simple", "Simple") {
        field("someString", FieldTypes.string)
        field("someInt", FieldTypes.int) { nullable() }
        field("someBoolean", FieldTypes.boolean) { nullable() }
    }


    val partyEntityDef = entity(
        "org.maiaframework.showcase.party",
        "Party",
        deletable = Deletable.TRUE,
        allowDeleteAll = AllowDeleteAll.TRUE,
    ) {
        refDtoFieldNames("displayName")
        isAbstract = true
        tableName(name = "party", viewName = "v_party")
        field("displayName", FieldTypes.string) {
            derived()
        }
        field(ClassFieldName.createdById.value, FieldTypes.uuid) {
            fieldDisplayName("Created By")
            tableColumnName(TableColumnName.createdById.value)
            nullable()
            modifiableBySystem()
            notCreatableByUser()
        }
        field(ClassFieldName.lastModifiedById.value, FieldTypes.uuid) {
            fieldDisplayName("Last Modified By")
            tableColumnName(TableColumnName.lastModifiedById.value)
            nullable()
            modifiableBySystem()
            notCreatableByUser()
        }
        field_lastModifiedTimestamp()
        field_lifecycleState()
    }


    val orgRoleEntityDef = entity(
        "org.maiaframework.showcase.org", "OrgRole",
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("displayName")
        field("key", orgRoleKeyStringType) {
            unique()
        }
        field("displayName", FieldTypes.string) {
            fieldDisplayName("Display Name")
        }
        field("description", FieldTypes.string) {
            fieldDisplayName("Description")
        }
        field_createdById(partyEntityDef)
        field_lastModifiedById(partyEntityDef)
        field_lastModifiedTimestamp()
    }


    val orgEntityDef = entity(
        "org.maiaframework.showcase.org",
        "Organization",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("orgName")
        superclass(partyEntityDef)
        typeDiscriminator("ORG")
        field("orgName", FieldTypes.string) {
            editableByUser()
            fieldDisplayName("Organization Name")
            lengthConstraint(max = 300)
        }
        crud {
            create {
                api { }
            }
            update {
                api {  }
            }
        }
    }


    val orgSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.org",
        "Org",
        entityDef = orgEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("orgName", "orgName")
        field("displayName", "displayName")
        field("id", "id")
        field("createdTimestamp")
    }


    val orgToOrgRoleEntityDef = simpleManyToManyEntity(
        "org.maiaframework.showcase.org",
        "OrgToOrgRole",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity(
            fieldName = "org",
            displayName = "Organization",
            orgEntityDef,
            IsEditableByUser.TRUE
        ),
        rightEntity = ReferencedEntity(
            fieldName = "role",
            displayName = "Role",
            orgRoleEntityDef,
            IsEditableByUser.TRUE
        )
    ) {
        description("A many-to-many join between Organizations and the roles that they may have.")
        effectiveRange(managedBy = EffectiveRangeManagedBy.SYSTEM)
    }


    val personEntityDef = entity(
        "org.maiaframework.showcase.person",
        "Person",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        superclass(partyEntityDef)
        typeDiscriminator("PER")
        field("firstName", firstNameStringTypeDef) {
            nullable()
            editableByUser()
            lengthConstraint(max = 100)
            fieldDisplayName("First Name")
        }
        field("lastName", lastNameStringTypeDef) {
            editableByUser()
            lengthConstraint(max = 100)
            fieldDisplayName("Last Name")
        }
    }


    val personSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.person",
        "Person",
        entityDef = personEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("firstName", "firstName")
        field("lastName", "lastName")
        field("displayName", "displayName")
        field("id", "id")
        field("createdTimestamp")
    }


    val userEntityDef = entity(
        "org.maiaframework.showcase.user",
        "User",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("displayName")
        superclass(personEntityDef)
        typeDiscriminator("USR")
        field("authorities", fieldListOf(ValueClassDefs.authority)) {
            fieldDisplayName("Authorities")
            editableByUser()
            withOptionsEnum("org.maiaframework.showcase.Authority")
        }
        field("encryptedPassword", FieldTypes.string) {
            modifiableBySystem()
            notCreatableByUser()
            masked()
            lengthConstraint(max = 100)
        }
        crud {
            authority(writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    val userEntityDetailViewPageDef = entityViewPage(userEntityDef)


    val userEntityCreatePageDef = entityCreatePage(userEntityDef)


    val userEntityEditPageDef = entityEditPage(userEntityDef)


    val userSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.user",
        "User",
        entityDef = userEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        field("authorities")
        field("encryptedPassword")
        field("firstName")
        field("lastName")
        field("displayName")
        field("id")
        field("createdTimestamp")
    }


    val userBlotterDef = blotter(
        userSearchableDtoDef,
        entityCreatePageDef = userEntityCreatePageDef,
        entityViewPageDef = userEntityDetailViewPageDef,
        entityEditPageDef = userEntityEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("displayName") { header("Display Name") }
        columnFromDto("firstName") { header("First Name") }
        columnFromDto("lastName") { header("Last Name") }
        columnFromDto("authorities") { header("Authorities") }
        columnFromDto("createdTimestamp") { header("Created") }
        columnFromDto("id") { header("ID") }
    }


    val userBlotterPageDef = blotterPage(userBlotterDef)


    val userGroupEntityDef = entity(
        "org.maiaframework.showcase.user",
        "UserGroup",
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("name")
        moduleName("ops")
        typeDiscriminator("UG")
        field("name", FieldTypes.string) {
            editableByUser()
            lengthConstraint(min = 3, max = 200)
        }
        field("description", FieldTypes.string) {
            editableByUser()
            lengthConstraint(max = 1000)
        }
        field("systemManaged", FieldTypes.boolean) {
            editableByUser()
        }
        field("authorities", fieldListOf(ValueClassDefs.authority)) {
            editableByUser()
            withOptionsEnum("org.maiaframework.showcase.Authority")
        }
    }


    val orgUserGroupEntityDef = entity(
        "org.maiaframework.showcase.org",
        "OrgUserGroup",
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        moduleName("ops")
        superclass(userGroupEntityDef)
        typeDiscriminator("OUG")
        foreignKey("org", orgEntityDef)
    }


    val userGroupMembershipEntityDef = manyToManyEntity(
        "org.maiaframework.showcase.user",
        "UserGroupMembership",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("user", "User", userEntityDef, IsEditableByUser.TRUE)
    ) {
        moduleName("ops")
        withEffectiveTimestamps()
        crud {
            authority(writeAuthority)
            create {
                api {}
            }
            update {
                api {}
            }
        }
    }


    val userGroupMembershipSearchableDtoDef = searchableDto(
        "org.maiaframework.showcase.user",
        "UserGroupMembership",
        userGroupMembershipEntityDef.entityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        moduleName("ops")
        field("id")
        field("userId", "user.id")
        field("userGroupId", "userGroup.id")
        field("userDisplayName", "user.displayName")
        field("userGroupName", "userGroup.name")
        field("effectiveFrom")
        field("effectiveTo")
    }


    val userGroupMembershipBlotterDef = blotter(
        userGroupMembershipSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("userDisplayName") { header("User") }
        columnFromDto("userGroupName") { header("Group") }
        columnFromDto("effectiveFrom") { header("Effective From") }
        columnFromDto("effectiveTo") { header("Effective To") }
        columnFromDto("userId") { header("User ID") }
        columnFromDto("userGroupId") { header("Group ID") }
        columnFromDto("id") { header("ID") }
    }


    val personSummarySearchableDef = searchableDto(
        "org.maiaframework.showcase.person",
        "PersonSummary",
        entityDef = personEntityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE
    ) {
        withPreAuthorize("hasAuthority('ROLE_ADMIN')")
        field("id", caseSensitive = true)
        field("firstName", caseSensitive = true)
        field("lastName", caseSensitive = true)
        field("createdTimestamp", caseSensitive = true)
    }


    val emailAddressEntityDef = entity(
        "org.maiaframework.showcase.contact",
        "EmailAddress",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        refDtoFieldNames("emailAddress")
        moduleName("ops")
        field("emailAddress", emailAddressStringType) {
            primaryKey()
            withEmailConstraint()
        }
        field_createdById(partyEntityDef)
    }


    val partyEmailAddressEntityDef = manyToManyEntity(
        "org.maiaframework.showcase.party.contact",
        "PartyEmailAddress",
        withEntityValidator = WithEntityValidator.TRUE,
        leftEntity = ReferencedEntity("party", "Party", partyEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("emailAddress", "Email Address", emailAddressEntityDef, IsEditableByUser.TRUE),
        versioned = true
    ) {
        moduleName("ops")
        withEffectiveTimestamps(hasSingleEffectiveRecord = false)
        field("isPrimaryContact", FieldTypes.boolean) {
            editableByUser()
        }
        field("purposes", fieldListOf(emailAddressPurposeEnumDef)) {
            editableByUser()
        }
        field_createdById(partyEntityDef)
        field_lastModifiedById(partyEntityDef)
        field_lastModifiedTimestamp()
    }


    val emailAddressVerificationEntityDef = entity(
        "org.maiaframework.showcase.party.contact",
        "EmailAddressVerification",
        versioned = true,
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE
    ) {
        moduleName("ops")
        foreignKey("emailAddress", emailAddressEntityDef)
        field("ipAddress", ipAddressStringType) {
            nullable()
            lengthConstraint(min = 11, max = 20)
        }
        field_createdById(partyEntityDef, nullable = true)
        field_lastModifiedById(partyEntityDef, nullable = true)
        field_lastModifiedTimestamp()
        withEffectiveTimestamps()
    }


}

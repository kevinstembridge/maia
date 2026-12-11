package org.maiaframework.amy

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.ValueClassDefs
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.WithGeneratedDto
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class AmySpec : AbstractSpec(appKey = AppKey("amy"), defaultSchemaName = SchemaName("amy")) {


    private val sysadminAuthority = authority("AMY_SYSADMIN") {
        description = "Global administration: users, user groups and any Amy project."
    }


    private val projectViewAuthority = authority("AMY_PROJECT_VIEW") {
        description = "View the dashboards of the Amy projects linked to the holder's user groups."
    }


    private val projectAdminAuthority = authority("AMY_PROJECT_ADMIN") {
        description = "Administer the Amy projects linked to the holder's user groups."
    }


    // Maia's own operations screens (the properties and feature toggles dashboards) gate on these. They are declared
    // here so the generated Kotlin and TypeScript authority types know them; the system administrators group holds them.
    private val maiaPropsReadAuthority = authority("MAIA_PROPS_READ") {
        description = "View the properties dashboard: every property, its value, source and history."
    }


    private val maiaPropsWriteAuthority = authority("MAIA_PROPS_WRITE") {
        description = "Set and remove property overrides."
    }


    private val maiaTogglesReadAuthority = authority("MAIA_TOGGLES_READ") {
        description = "View the feature toggles dashboard: each toggle, its state, strategies and history."
    }


    private val maiaTogglesWriteAuthority = authority("MAIA_TOGGLES_WRITE") {
        description = "Change the activation of a feature toggle."
    }


    // Declared before the screens that use it: properties initialise in order.
    private val sysadminOnly = "hasAuthority('AMY_SYSADMIN')"


    private val emailAddressStringType = stringType("org.maiaframework.domain.contact", "EmailAddress") {
        provided()
    }


    private val userStateEnumDef = enumDef("org.maiaframework.amy.user.UserState") {
        withTypescript()
        value("ACTIVE") {
            displayName = "Active"
            description = "The user can sign in."
        }
        value("DEACTIVATED") {
            displayName = "Deactivated"
            description = "The user can no longer sign in. Users are never deleted."
        }
    }


    private val userEntityDef = entity(
        "org.maiaframework.amy.user",
        "User",
    ) {
        refDtoFieldNames("name")
        field("emailAddress", emailAddressStringType) {
            unique()
            lengthConstraint(max = 320)
        }
        field("name", FieldTypes.string) {
            lengthConstraint(max = 200)
        }
        field("encryptedPassword", FieldTypes.string) {
            nullable()
            modifiableBySystem()
            notCreatableByUser()
            masked()
            lengthConstraint(max = 200)
        }
        field("state", FieldTypes.enum(userStateEnumDef)) {
            modifiableBySystem()
        }
        field("authorities", fieldListOf(ValueClassDefs.authority)) {
            modifiableBySystem()
        }
    }


    private val userSearchableDtoDef = searchableDto(
        entityDef = userEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("name")
        field("emailAddress")
        field("state")
        field("createdTimestamp")
    }


    private val userBlotterDef = blotter(
        userSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("name") { header("Name") }
        columnFromDto("emailAddress") { header("Email") }
        columnFromDto("state") { header("State") }
        columnFromDto("createdTimestamp") { header("Created") }
    }


    private val userBlotterPageDef = blotterPage(userBlotterDef)


    private val userGroupEntityDef = entity(
        "org.maiaframework.amy.user",
        "UserGroup",
        deletable = Deletable.TRUE,
    ) {
        refDtoFieldNames("name")
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            unique(withExistsEndpoint = true)
            editableByUser()
            lengthConstraint(min = 1, max = 200)
        }
        field("description", FieldTypes.string) {
            fieldDisplayName("Description")
            nullable()
            editableByUser()
            lengthConstraint(max = 1000)
        }
        field("authorities", fieldListOf(ValueClassDefs.authority)) {
            fieldDisplayName("Authorities")
            editableByUser()
            withOptionsEnum("org.maiaframework.amy.Authority")
        }
    }


    private val userGroupSearchableDtoDef = searchableDto(
        entityDef = userGroupEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("name")
        field("description")
        field("authorities")
        field("createdTimestamp")
    }


    private val userGroupViewPageDef = entityViewPage(userGroupEntityDef)


//    private val userGroupEditPageDef = entityEditPage(userGroupEntityDef) {
//        authority = sysadminAuthority
//    }


//    private val userGroupCreatePageDef = entityCreatePage(userGroupEntityDef) {
//        authority = sysadminAuthority
//    }


    private val userGroupBlotterDef = blotter(
        userGroupSearchableDtoDef,
        entityCreatePageDef = null,//userGroupCreatePageDef,
        entityViewPageDef = userGroupViewPageDef,
        entityEditPageDef = null,//userGroupEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
//        editActionColumn()
        columnFromDto("name") { header("Name") }
        columnFromDto("description") { header("Description") }
        columnFromDto("authorities") { header("Authorities") }
        columnFromDto("createdTimestamp") { header("Created") }
//        deleteActionColumn()
    }


    private val userGroupBlotterPageDef = blotterPage(userGroupBlotterDef)


    private val userGroupMembershipEntityDef = manyToManyEntity(
        "org.maiaframework.amy.user",
        "UserGroupMembership",
        recordVersionHistory = true,
        deletable = Deletable.TRUE,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("user", "User", userEntityDef, IsEditableByUser.TRUE),
    )


    private val userGroupMembershipSearchableDtoDef = searchableDto(
        entityDef = userGroupMembershipEntityDef.entityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("userId", "user.id")
        field("userGroupId", "userGroup.id")
        field("userName", "user.name")
        field("userGroupName", "userGroup.name")
    }


    private val userGroupMembershipBlotterDef = blotter(
        userGroupMembershipSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("userName") { header("User") }
        columnFromDto("userGroupName") { header("Group") }
//        deleteActionColumn()
    }


    private val userGroupMembershipBlotterPageDef = blotterPage(userGroupMembershipBlotterDef)


    private val amyProjectEntityDef = entity(
        "org.maiaframework.amy.project",
        "AmyProject",
        deletable = Deletable.TRUE,
    ) {
        refDtoFieldNames("name")
        field("name", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Name")
            unique()
            lengthConstraint(min = 1, max = 200)
        }
        foreignKey("createdBy", userEntityDef, fieldDisplayName = "Created By")
        field("jiraFilterId", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Jira Filter Id")
            nullable()
            lengthConstraint(max = 50)
        }
        field("boardId", FieldTypes.long) {
            modifiableBySystem()
            fieldDisplayName("Board Id")
        }
        field("triageColumn", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Triage Column")
            lengthConstraint(max = 200)
        }
        field("backlogColumns", fieldListOf(FieldTypes.string)) {
            modifiableBySystem()
            fieldDisplayName("Backlog Columns")
        }
        field("doneColumn", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Done Column")
            lengthConstraint(max = 200)
        }
        field("waitingColumns", fieldListOf(FieldTypes.string)) {
            modifiableBySystem()
            fieldDisplayName("Waiting Columns")
        }
        field_lastModifiedTimestamp()
    }


    /** One Amy project's Age thresholds, in whole days, for one board column (keyed by name, ADR-0010). Defaults are applied at read time. No version history: nothing reads it, and saving replaces the rows. */
    private val ageThresholdEntityDef = entity(
        "org.maiaframework.amy.project",
        "AgeThreshold",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
    ) {
        foreignKey("amyProject", amyProjectEntityDef, fieldDisplayName = "Amy Project")
        field("columnName", FieldTypes.string) {
            fieldDisplayName("Column Name")
            lengthConstraint(min = 1, max = 200)
        }
        field("warningDays", FieldTypes.int) {
            fieldDisplayName("Warning Days")
        }
        field("overdueDays", FieldTypes.int) {
            fieldDisplayName("Overdue Days")
        }
        field("criticalDays", FieldTypes.int) {
            fieldDisplayName("Critical Days")
        }
        index {
            withFieldAscending("amyProject")
            withFieldAscending("columnName")
            unique()
        }
    }


    /** A date with a label that a user of one Amy project defines to mark on that project's charts, such as a planning milestone. Saving replaces the rows. */
    private val projectMarkerEntityDef = entity(
        "org.maiaframework.amy.project",
        "ProjectMarker",
        recordVersionHistory = false,
        deletable = Deletable.TRUE,
    ) {
        foreignKey("amyProject", amyProjectEntityDef, fieldDisplayName = "Amy Project")
        field("markerDate", FieldTypes.localDate) {
            fieldDisplayName("Marker Date")
        }
        field("label", FieldTypes.string) {
            fieldDisplayName("Label")
            lengthConstraint(min = 1, max = 100)
        }
    }


    private val groupProjectLinkEntityDef = manyToManyEntity(
        "org.maiaframework.amy.project",
        "GroupProjectLink",
        recordVersionHistory = true,
        deletable = Deletable.TRUE,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("amyProject", "Amy Project", amyProjectEntityDef, IsEditableByUser.TRUE),
    )


    private val groupProjectLinkSearchableDtoDef = searchableDto(
        entityDef = groupProjectLinkEntityDef.entityDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("userGroupId", "userGroup.id")
        field("amyProjectId", "amyProject.id")
        field("userGroupName", "userGroup.name")
        field("amyProjectName", "amyProject.name")
    }


    private val groupProjectLinkBlotterDef = blotter(
        groupProjectLinkSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("userGroupName") { header("Group") }
        columnFromDto("amyProjectName") { header("Amy Project") }
//        deleteActionColumn()
    }


    private val groupProjectLinkBlotterPageDef = blotterPage(groupProjectLinkBlotterDef)


    private val loginRequestDtoDef = requestDto(
        "org.maiaframework.amy.login",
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


    private val loginFormDef = angularForm(loginRequestDtoDef) {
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


}

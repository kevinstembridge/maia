package org.maiaframework.amy

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.ValueClassDefs
import org.maiaframework.gen.spec.definition.flags.AllowFindAll
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.WithGeneratedDto
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * amy's entities. The generated CRUD, blotters and pages here are the system admin's screens, so every one of them is
 * gated by AMY_SYSADMIN alone; per-project access is a hand-written service (see the amy spec).
 */
@Suppress("unused")
class AmySpec : AbstractSpec(appKey = AppKey("amy"), defaultSchemaName = SchemaName("amy")) {


    val sysadminAuthority = authority("AMY_SYSADMIN") {
        description = "Global administration: users, user groups, the Jira project allowlist and any Amy project."
    }


    val projectViewAuthority = authority("AMY_PROJECT_VIEW") {
        description = "View the dashboards of the Amy projects linked to the holder's user groups."
    }


    val projectAdminAuthority = authority("AMY_PROJECT_ADMIN") {
        description = "Administer the Amy projects linked to the holder's user groups."
    }


    // Maia's own operations screens (the properties and feature toggles dashboards) gate on these. They are declared
    // here so the generated Kotlin and TypeScript authority types know them; the system administrators group holds them.
    val maiaPropsReadAuthority = authority("MAIA_PROPS_READ") {
        description = "View the properties dashboard: every property, its value, source and history."
    }


    val maiaPropsWriteAuthority = authority("MAIA_PROPS_WRITE") {
        description = "Set and remove property overrides."
    }


    val maiaTogglesReadAuthority = authority("MAIA_TOGGLES_READ") {
        description = "View the feature toggles dashboard: each toggle, its state, strategies and history."
    }


    val maiaTogglesWriteAuthority = authority("MAIA_TOGGLES_WRITE") {
        description = "Change the activation of a feature toggle."
    }


    // Declared before the screens that use it: properties initialise in order.
    private val sysadminOnly = "hasAuthority('AMY_SYSADMIN')"


    val emailAddressStringType = stringType("org.maiaframework.domain.contact", "EmailAddress") {
        provided()
    }


    val userStateEnumDef = enumDef("org.maiaframework.amy.user.UserState") {
        withTypescript()
        value("INVITED") {
            displayName = "Invited"
            description = "The account exists but its owner has not yet set a password."
        }
        value("ACTIVE") {
            displayName = "Active"
            description = "The user can sign in."
        }
        value("DEACTIVATED") {
            displayName = "Deactivated"
            description = "The user can no longer sign in. Users are never deleted."
        }
    }


    val userEntityDef = entity(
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
        // When the user's outstanding invite stops working; null once it is used, revoked or replaced by nothing.
        // Denormalised from the invitation table so the Users screen can list it without a join.
        field("inviteExpiresTimestamp", FieldTypes.instant) {
            nullable()
            modifiableBySystem()
        }
    }


    val invitationPurposeEnumDef = enumDef("org.maiaframework.amy.user.InvitationPurpose") {
        withTypescript()
        value("INVITE") {
            displayName = "Invite"
            description = "A link that lets an invited person choose a password."
        }
        value("RESET") {
            displayName = "Reset"
            description = "A link that lets an active user choose a new password."
        }
    }


    /**
     * A single-use token for setting a password. Only the SHA-256 hash of the token is stored, never the token. No
     * history is kept. Written by the hand-written account service only.
     */
    val invitationEntityDef = entity(
        "org.maiaframework.amy.user",
        "Invitation",
        recordVersionHistory = false,
    ) {
        foreignKey("user", userEntityDef, fieldDisplayName = "User")
        field("purpose", FieldTypes.enum(invitationPurposeEnumDef))
        field("tokenHash", FieldTypes.string) {
            unique()
            lengthConstraint(max = 64)
        }
        field("expiresTimestamp", FieldTypes.instant)
        field("usedTimestamp", FieldTypes.instant) {
            nullable()
            modifiableBySystem()
        }
    }


    val userSearchableDtoDef = searchableDto(
        "org.maiaframework.amy.user",
        "User",
        entityDef = userEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("name")
        field("emailAddress")
        field("state")
        field("inviteExpiresTimestamp")
        field("createdTimestamp")
    }


    // No generated create, edit or delete: accounts are made and changed only through the hand-written account service.
    val userBlotterDef = blotter(
        userSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("name") { header("Name") }
        columnFromDto("emailAddress") { header("Email") }
        columnFromDto("state") { header("State") }
        columnFromDto("inviteExpiresTimestamp") { header("Invite expires") }
        columnFromDto("createdTimestamp") { header("Created") }
    }


    val userBlotterPageDef = blotterPage(userBlotterDef)


    val userGroupEntityDef = entity(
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
        sysadminCrud()
    }


    val userGroupSearchableDtoDef = searchableDto(
        "org.maiaframework.amy.user",
        "UserGroup",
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


    val userGroupViewPageDef = entityViewPage(userGroupEntityDef)


    val userGroupEditPageDef = entityEditPage(userGroupEntityDef) {
        authority = sysadminAuthority
    }


    val userGroupCreatePageDef = entityCreatePage(userGroupEntityDef) {
        authority = sysadminAuthority
    }


    val userGroupBlotterDef = blotter(
        userGroupSearchableDtoDef,
        entityCreatePageDef = userGroupCreatePageDef,
        entityViewPageDef = userGroupViewPageDef,
        entityEditPageDef = userGroupEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("name") { header("Name") }
        columnFromDto("description") { header("Description") }
        columnFromDto("authorities") { header("Authorities") }
        columnFromDto("createdTimestamp") { header("Created") }
        deleteActionColumn()
    }


    val userGroupBlotterPageDef = blotterPage(userGroupBlotterDef)


    val userGroupMembershipEntityDef = manyToManyEntity(
        "org.maiaframework.amy.user",
        "UserGroupMembership",
        recordVersionHistory = true,
        deletable = Deletable.TRUE,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("user", "User", userEntityDef, IsEditableByUser.TRUE),
    ) {
        sysadminCrud()
    }


    val userGroupMembershipSearchableDtoDef = searchableDto(
        "org.maiaframework.amy.user",
        "UserGroupMembership",
        userGroupMembershipEntityDef.entityDef,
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


    val userGroupMembershipBlotterDef = blotter(
        userGroupMembershipSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("userName") { header("User") }
        columnFromDto("userGroupName") { header("Group") }
        deleteActionColumn()
    }


    val userGroupMembershipBlotterPageDef = blotterPage(userGroupMembershipBlotterDef)


    val jiraProjectAllowlistEntryEntityDef = entity(
        "org.maiaframework.amy.jira",
        "JiraProjectAllowlistEntry",
        deletable = Deletable.TRUE,
    ) {
        refDtoFieldNames("jiraProjectKey")
        field("jiraProjectKey", FieldTypes.string) {
            fieldDisplayName("Jira Project Key")
            unique(withExistsEndpoint = true)
            editableByUser()
            lengthConstraint(min = 1, max = 50)
        }
        sysadminCrud()
    }


    val jiraProjectAllowlistEntrySearchableDtoDef = searchableDto(
        "org.maiaframework.amy.jira",
        "JiraProjectAllowlistEntry",
        entityDef = jiraProjectAllowlistEntryEntityDef,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedDto = WithGeneratedDto.TRUE
    ) {
        withPreAuthorize(sysadminOnly)
        field("id")
        field("jiraProjectKey")
        field("createdTimestamp")
    }


    val jiraProjectAllowlistEntryViewPageDef = entityViewPage(jiraProjectAllowlistEntryEntityDef)


    val jiraProjectAllowlistEntryEditPageDef = entityEditPage(jiraProjectAllowlistEntryEntityDef) {
        authority = sysadminAuthority
    }


    val jiraProjectAllowlistEntryCreatePageDef = entityCreatePage(jiraProjectAllowlistEntryEntityDef) {
        authority = sysadminAuthority
    }


    val jiraProjectAllowlistEntryBlotterDef = blotter(
        jiraProjectAllowlistEntrySearchableDtoDef,
        entityCreatePageDef = jiraProjectAllowlistEntryCreatePageDef,
        entityViewPageDef = jiraProjectAllowlistEntryViewPageDef,
        entityEditPageDef = jiraProjectAllowlistEntryEditPageDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        viewActionColumn()
        editActionColumn()
        columnFromDto("jiraProjectKey") { header("Jira Project Key") }
        columnFromDto("createdTimestamp") { header("Added") }
        deleteActionColumn()
    }


    val jiraProjectAllowlistEntryBlotterPageDef = blotterPage(jiraProjectAllowlistEntryBlotterDef)


    /**
     * An Amy project: what a team looks at on its dashboard. Created through a hand-written flow (ticket 06), not by
     * generated CRUD, so no field is editable by a user here.
     */
    val amyProjectEntityDef = entity(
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
        field("jiraProjectKeys", fieldListOf(FieldTypes.string)) {
            modifiableBySystem()
            fieldDisplayName("Jira Project Keys")
        }
        field("jql", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("JQL")
            nullable()
            lengthConstraint(max = 4000)
        }
        field("boardId", FieldTypes.long) {
            modifiableBySystem()
            fieldDisplayName("Board Id")
        }
        field("startColumn", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Start Column")
            lengthConstraint(max = 200)
        }
        field("doneColumn", FieldTypes.string) {
            modifiableBySystem()
            fieldDisplayName("Done Column")
            lengthConstraint(max = 200)
        }
        field_lastModifiedTimestamp()
    }


    val groupProjectLinkEntityDef = manyToManyEntity(
        "org.maiaframework.amy.project",
        "GroupProjectLink",
        recordVersionHistory = true,
        deletable = Deletable.TRUE,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("amyProject", "Amy Project", amyProjectEntityDef, IsEditableByUser.TRUE),
    ) {
        sysadminCrud()
    }


    val groupProjectLinkSearchableDtoDef = searchableDto(
        "org.maiaframework.amy.project",
        "GroupProjectLink",
        groupProjectLinkEntityDef.entityDef,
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


    val groupProjectLinkBlotterDef = blotter(
        groupProjectLinkSearchableDtoDef,
        withGeneratedDto = WithGeneratedDto.TRUE,
        withGeneratedEndpoint = WithGeneratedEndpoint.TRUE,
        withGeneratedFindAllFunction = WithGeneratedFindAllFunction.TRUE,
    ) {
        columnFromDto("userGroupName") { header("Group") }
        columnFromDto("amyProjectName") { header("Amy Project") }
        deleteActionColumn()
    }


    val groupProjectLinkBlotterPageDef = blotterPage(groupProjectLinkBlotterDef)


    private fun org.maiaframework.gen.spec.definition.builders.EntityDefBuilder.sysadminCrud() {

        crud {
            authority(sysadminAuthority)
            create { api {} }
            update { api {} }
            delete { api {} }
        }

    }


    val loginRequestDtoDef = requestDto(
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


}

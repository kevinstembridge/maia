package org.maiaframework.amy

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.ValueClassDefs
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * amy's entities. User, UserGroup and UserGroupMembership are here; the allowlist, Amy project and
 * group-to-project link entities arrive with the tickets that need them.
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


    val emailAddressStringType = stringType("org.maiaframework.domain.contact", "EmailAddress") {
        provided()
    }


    val userStateEnumDef = enumDef("org.maiaframework.amy.user.UserState") {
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
    }


    val userGroupEntityDef = entity(
        "org.maiaframework.amy.user",
        "UserGroup",
    ) {
        refDtoFieldNames("name")
        field("name", FieldTypes.string) {
            unique()
            lengthConstraint(min = 1, max = 200)
        }
        field("description", FieldTypes.string) {
            nullable()
            lengthConstraint(max = 1000)
        }
        field("authorities", fieldListOf(ValueClassDefs.authority)) {
            modifiableBySystem()
        }
    }


    val userGroupMembershipEntityDef = manyToManyEntity(
        "org.maiaframework.amy.user",
        "UserGroupMembership",
        recordVersionHistory = true,
        leftEntity = ReferencedEntity("userGroup", "User Group", userGroupEntityDef, IsEditableByUser.TRUE),
        rightEntity = ReferencedEntity("user", "User", userEntityDef, IsEditableByUser.TRUE),
    )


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

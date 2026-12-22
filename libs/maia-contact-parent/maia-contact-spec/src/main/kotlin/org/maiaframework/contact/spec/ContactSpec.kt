package org.maiaframework.contact.spec

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * The contact mechanism model (ADR-0016).
 *
 * An application that links to one of these entities instantiates this spec and passes the
 * EntityDef to `foreignKey()`, without adding this spec's `modelDef` to its own `modelDefs`.
 */
@Suppress("MemberVisibilityCanBePrivate")
class ContactSpec : AbstractSpec(appKey = AppKey("maia_contact"), defaultSchemaName = SchemaName("contact")) {


    val geographicBoundaryTypeDef = enumDef("org.maiaframework.contact", "GeographicBoundaryType") {
        value("COUNTRY")
        value("STATE_OR_PROVINCE")
        value("CITY")
        value("POSTAL_CODE")
    }


    val contactMechanismEntityDef = entity(
        "org.maiaframework.contact", "ContactMechanism",
        recordVersionHistory = false,
    ) {
        daoHasSpringAnnotation = false
        isAbstract = true
    }


    val postalAddressEntityDef = entity(
        "org.maiaframework.contact", "PostalAddress",
        recordVersionHistory = false,
    ) {
        daoHasSpringAnnotation = false
        superclass(contactMechanismEntityDef)
        typeDiscriminator("PA")
        field("addressLine1", FieldTypes.string) {
            modifiableBySystem()
            lengthConstraint(max = 200)
        }
        field("addressLine2", FieldTypes.string) {
            modifiableBySystem()
            nullable()
            lengthConstraint(max = 200)
        }
        field("addressLine3", FieldTypes.string) {
            modifiableBySystem()
            nullable()
            lengthConstraint(max = 200)
        }
    }


    /** Has no target: each application links it to its own records with its own tables. */
    val contactMechanismApplicationEntityDef = entity(
        "org.maiaframework.contact", "ContactMechanismApplication",
        recordVersionHistory = false,
    ) {
        daoHasSpringAnnotation = false
        foreignKey("contactMechanism", contactMechanismEntityDef)
        field("label", FieldTypes.string) {
            modifiableBySystem()
            nullable()
            lengthConstraint(max = 100)
        }
        field("fromDate", FieldTypes.localDate)
        field("thruDate", FieldTypes.localDate) {
            modifiableBySystem()
            nullable()
        }
    }


    /**
     * Reference data is written by SQL, so this entity has no version history. "within" is a plain
     * id because a spec cannot declare a self-reference. The application's migration adds that
     * foreign key by hand.
     */
    val geographicBoundaryEntityDef = entity(
        "org.maiaframework.contact", "GeographicBoundary",
        recordVersionHistory = false,
    ) {
        daoHasSpringAnnotation = false
        field("type", geographicBoundaryTypeDef)
        field("name", FieldTypes.string) {
            lengthConstraint(max = 200)
        }
        field("code", FieldTypes.string) {
            nullable()
            lengthConstraint(max = 20)
        }
        field("abbreviation", FieldTypes.string) {
            nullable()
            lengthConstraint(max = 20)
        }
        field("withinId", FieldTypes.uuid) {
            nullable()
        }
    }


    val postalAddressBoundaryEntityDef = entity(
        "org.maiaframework.contact", "PostalAddressBoundary",
        recordVersionHistory = false,
    ) {
        daoHasSpringAnnotation = false
        foreignKey("postalAddress", postalAddressEntityDef)
        foreignKey("geographicBoundary", geographicBoundaryEntityDef)
        field("fromDate", FieldTypes.localDate)
        field("thruDate", FieldTypes.localDate) {
            modifiableBySystem()
            nullable()
        }
    }


}

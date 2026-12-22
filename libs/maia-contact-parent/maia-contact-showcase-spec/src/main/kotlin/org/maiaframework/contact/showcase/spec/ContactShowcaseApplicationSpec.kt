package org.maiaframework.contact.showcase.spec

import org.maiaframework.contact.spec.ContactSpec
import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.ApplicationSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.ModelDef
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


@Suppress("unused")
class ContactShowcaseApplicationSpec : ApplicationSpec(
    defaultPackageName = "org.maiaframework.contact.showcase",
    hazelcastConfigRequiresSpringComponentAnnotation = false
) {


    override val modelDefs: List<ModelDef> = listOf(ContactShowcaseSpec().modelDef)


}


@Suppress("MemberVisibilityCanBePrivate")
class ContactShowcaseSpec : AbstractSpec(appKey = AppKey("maia_contact_showcase"), defaultSchemaName = SchemaName("showcase")) {


    /** Not added to this spec's `modelDef`: the module ships its own code. */
    private val contactSpec = ContactSpec()


    /** Stands in for an application record, such as a Party, that uses a Contact Mechanism. */
    val venueContactEntityDef = entity(
        "org.maiaframework.contact.showcase", "VenueContact",
        recordVersionHistory = false,
        withEntityValidator = WithEntityValidator.TRUE,
    ) {
        field("venueName", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
        foreignKey("application", contactSpec.contactMechanismApplicationEntityDef)
        index {
            withFieldAscending("application")
            unique()
        }
    }


}

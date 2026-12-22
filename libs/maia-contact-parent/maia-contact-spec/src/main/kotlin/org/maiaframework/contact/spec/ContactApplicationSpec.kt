package org.maiaframework.contact.spec

import org.maiaframework.gen.spec.ApplicationSpec
import org.maiaframework.gen.spec.definition.ModelDef


@Suppress("unused")
class ContactApplicationSpec : ApplicationSpec(
    defaultPackageName = "org.maiaframework.contact",
    hazelcastConfigRequiresSpringComponentAnnotation = false
) {


    override val modelDefs: List<ModelDef> = listOf(ContactSpec().modelDef)


}

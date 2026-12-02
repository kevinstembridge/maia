package org.maiaframework.amy

import org.maiaframework.gen.spec.ApplicationSpec
import org.maiaframework.gen.spec.definition.ModelDef


@Suppress("unused")
class AmyApplicationSpec : ApplicationSpec("org.maiaframework.amy") {


    override val modelDefs: List<ModelDef> = listOf(
        AmySpec().modelDef
    )


}

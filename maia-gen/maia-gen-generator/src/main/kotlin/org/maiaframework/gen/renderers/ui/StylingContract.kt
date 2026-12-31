package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.EntityBaseName
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.lang.text.StringFunctions.toKebabCase


/**
 * The class names of the Styling contract that depend on a name in the Spec. Applications style these classes, so
 * renaming one is a breaking change (docs/adr/0021). docs/ui-styling.md lists the whole contract.
 */
object StylingContract {


    fun detailViewClasses(entityBaseName: EntityBaseName): String =
        withVariant("maia-detail-view", entityBaseName.value)


    fun detailRowClasses(classFieldName: ClassFieldName): String =
        withVariant("maia-detail-row", classFieldName.value)


    private fun withVariant(className: String, nameInSpec: String): String =
        "$className $className--${toKebabCase(nameInSpec)}"


}

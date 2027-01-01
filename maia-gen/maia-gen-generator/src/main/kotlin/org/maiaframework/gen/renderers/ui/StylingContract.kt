package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.EntityBaseName
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.lang.text.StringFunctions.toKebabCase
import org.maiaframework.types.StringType


/**
 * The class names of the Styling contract that depend on a name in the Spec. Applications style these classes, so
 * renaming one is a breaking change (docs/adr/0021). docs/ui-styling.md lists the whole contract.
 */
object StylingContract {


    /** The host element of every generated dialog has this class. */
    const val DIALOG_CLASS = "maia-dialog"


    fun hostClassesOfForm(inlineFormOrDialog: InlineFormOrDialog): String? =
        when (inlineFormOrDialog) {
            InlineFormOrDialog.DIALOG -> DIALOG_CLASS
            InlineFormOrDialog.INLINE_FORM -> null
        }


    fun detailViewClasses(entityBaseName: EntityBaseName): String =
        withVariant("maia-detail-view", entityBaseName.value)


    fun detailRowClasses(classFieldName: ClassFieldName): String =
        withVariant("maia-detail-row", classFieldName.value)


    /** @param entityOrFormName the base name of the Entity, or of a form that is not for an Entity */
    fun formClasses(entityOrFormName: StringType<*>): String =
        withVariant("maia-form", entityOrFormName.value)


    /** The wrapper of a form field, which holds everything that is laid out as one item. */
    fun formFieldClasses(fieldName: String): String =
        withVariant("maia-form-field", fieldName)


    /** @param blotterName the base name of the blotter's component, which ends in "Blotter" */
    fun blotterClasses(blotterName: String): String =
        withVariant("maia-blotter", blotterName.removeSuffix("Blotter"))


    private fun withVariant(className: String, nameInSpec: String): String =
        "$className $className--${toKebabCase(nameInSpec)}"


}

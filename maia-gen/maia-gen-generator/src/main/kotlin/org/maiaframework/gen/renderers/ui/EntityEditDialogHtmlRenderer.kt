package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.EntityUpdateApiDef
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog

class EntityEditDialogHtmlRenderer(
    private val updateApiDef: EntityUpdateApiDef,
    override val chipFields: List<ManyToManyChipFieldDef> = emptyList()
) : AbstractCrudFormHtmlRenderer(
    updateApiDef.entityDef,
    InlineFormOrDialog.DIALOG
) {


    override val dialogTitle = "Edit"


    override val formFields: List<AngularFormFieldDef> = updateApiDef.htmlFormFields


    override fun renderedFilePath(): String {

        return this.updateApiDef.angularDialogComponentNames.htmlRenderedFilePath

    }


}

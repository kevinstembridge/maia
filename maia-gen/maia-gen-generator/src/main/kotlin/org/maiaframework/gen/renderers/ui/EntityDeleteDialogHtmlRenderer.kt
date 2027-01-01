package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.EntityDeleteApiDef

class EntityDeleteDialogHtmlRenderer(private val deleteApiDef: EntityDeleteApiDef) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {

        return this.deleteApiDef.dialogHtmlRenderedFilePath

    }


    override fun renderSource(): String {

        append("""
            |<h1 mat-dialog-title>Delete?</h1>
            |<div mat-dialog-content>
            |    @if (problemDetail()) {
            |        <p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>
            |    }
            |    <p class="maia-dialog-message">Do you want to delete this record?</p>
            |</div>
            |<div class="maia-form-actions" mat-dialog-actions>
            |    <button class="maia-submit-button" mat-flat-button type="button" (click)="onYes()" cdkFocusInitial>Yes</button>
            |    <button class="maia-cancel-button" mat-button type="button" (click)="onCancel()">Cancel</button>
            |</div>
            |""".trimMargin())

        return sourceCode.toString()

    }


}

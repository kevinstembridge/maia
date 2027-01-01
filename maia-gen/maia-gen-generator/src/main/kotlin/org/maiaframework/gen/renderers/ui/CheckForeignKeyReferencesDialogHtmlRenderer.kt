package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.EntityDef

class CheckForeignKeyReferencesDialogHtmlRenderer(private val entityDef: EntityDef) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {

        return this.entityDef.checkForeignKeyReferencesDialogComponentNames.htmlRenderedFilePath

    }


    override fun renderSource(): String {

        append("""
            |<h1 mat-dialog-title>Checking Foreign Key References</h1>
            |<div mat-dialog-content>
            |    @if (checking) {
            |        <div class="maia-loading"><mat-spinner></mat-spinner></div>
            |    }
            |    <app-message-panel [messageDetails]="messageDetails()"></app-message-panel>
            |</div>
            |<div class="maia-form-actions" mat-dialog-actions>
            |    <button class="maia-cancel-button" mat-button type="button" (click)="onCancel()">Cancel</button>
            |</div>
            |""".trimMargin())

        return sourceCode.toString()

    }


}

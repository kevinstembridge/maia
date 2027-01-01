package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.MaiaGenConstants


class CheckForeignKeyReferencesDialogComponentRenderer(private val entityDef: EntityDef) : AbstractTypescriptRenderer() {


    init {

        addImport("@angular/core", "Component")
        addImport("@angular/core", "inject")
        addImport("@angular/core", "OnInit")
        addImport("@angular/core", "signal")
        addImport("@angular/material/dialog", "MatDialog")
        addImport("@angular/material/dialog", "MatDialogRef")
        addImport("@angular/material/dialog", "MAT_DIALOG_DATA")
        addImport("@angular/material/dialog", "MatDialogTitle")
        addImport("@angular/material/dialog", "MatDialogContent")
        addImport("@angular/material/dialog", "MatDialogActions")
        addImport("rxjs", "of")
        addImport("rxjs/operators", "catchError")
        addImport("rxjs/operators", "tap")
        addImport(MaiaGenConstants.FOREIGN_KEY_REFERENCE_SERVICE_TYPESCRIPT_IMPORT)
        addImport("@angular/material/button", "MatButtonModule")
        addImport("@angular/material/progress-spinner", "MatProgressSpinnerModule")
        addImport("@maia/maia-ui", "MessageDetails")
        addImport("@maia/maia-ui", "MessagePanelComponent")

    }


    override fun renderedFilePath(): String {

        return entityDef.checkForeignKeyReferencesDialogComponentNames.componentRenderedFilePath

    }


    override fun renderSourceBody() {

        append("""


            @Component({
                imports: [MatDialogTitle, MatDialogContent, MatProgressSpinnerModule, MessagePanelComponent, MatDialogActions, MatButtonModule],
                host: {class: '${StylingContract.DIALOG_CLASS}'},
                selector: '${this.entityDef.checkForeignKeyReferencesDialogComponentNames.componentSelector}',
                templateUrl: './${this.entityDef.checkForeignKeyReferencesDialogComponentNames.htmlFileName}'
            })
            export class ${this.entityDef.checkForeignKeyReferencesDialogComponentNames.componentName} implements OnInit {
            
                
                checking: boolean = false;


                messageDetails = signal(new MessageDetails());


                private readonly dialogRef = inject(MatDialogRef<${this.entityDef.checkForeignKeyReferencesDialogComponentNames.componentName}>);


                private readonly dto = inject<any>(MAT_DIALOG_DATA);


                private readonly foreignKeyReferenceService = inject(${MaiaGenConstants.FOREIGN_KEY_REFERENCE_SERVICE_CLASS_NAME});

            
                ngOnInit() {
            
                    this.foreignKeyReferenceService.check${this.entityDef.entityBaseName}ForReferences(this.dto.id)
                      .pipe(
                        tap(() => this.checking = true),
                        catchError(err => {
                          const errDetails = new MessageDetails();
                          errDetails.setErrorDetailsFromHttpError(err);
                          this.messageDetails.set(errDetails);
                          return of(null);
                        }),
                        tap(() => this.checking = false)
                      ).subscribe(
                        res => {
                          if (res?.exists) {
                            const errorDetails = new MessageDetails();
                            errorDetails.setErrorMessage('Foreign key references to entity ' + res.entityKey + ' exist.');
                            this.messageDetails.set(errorDetails);
                          } else {
                            this.dialogRef.close(true);
                          }
                        }
                      );
            
                }
            
            
                onCancel() {
                    this.dialogRef.close();
                }
            
            
            }""".trimIndent())

    }


}

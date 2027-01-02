import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {DatePipe} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle} from '@angular/material/dialog';

export interface AbandonJobDialogData {
    jobName: string;
    startTimestamp: string;
}

/** Closes with true if the user confirms. */
@Component({
    selector: 'maia-abandon-job-dialog',
    host: {class: 'maia-dialog maia-abandon-job-dialog'},
    templateUrl: './abandon-job-dialog.component.html',
    changeDetection: ChangeDetectionStrategy.OnPush,
    imports: [DatePipe, MatDialogTitle, MatDialogContent, MatDialogActions, MatButtonModule]
})
export class AbandonJobDialogComponent {


    readonly data = inject<AbandonJobDialogData>(MAT_DIALOG_DATA);


    private readonly dialogRef = inject(MatDialogRef<AbandonJobDialogComponent, boolean>);


    onConfirm(): void {

        this.dialogRef.close(true);

    }


    onCancel(): void {

        this.dialogRef.close();

    }


}

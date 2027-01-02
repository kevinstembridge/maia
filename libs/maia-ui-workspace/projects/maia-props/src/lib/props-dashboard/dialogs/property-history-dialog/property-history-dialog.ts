import {Component, Inject} from '@angular/core';
import {DatePipe} from '@angular/common';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle} from '@angular/material/dialog';
import {MatButtonModule} from '@angular/material/button';
import {PropertyHistoryItemResponseDto} from '@app/gen-components/org/maiaframework/props/PropertyHistoryItemResponseDto';

export interface PropertyHistoryDialogData {
    propertyName: string;
    historyItems: PropertyHistoryItemResponseDto[];
}

@Component({
    selector: 'maia-property-history-dialog',
    host: {class: 'maia-dialog maia-prop-history-dialog'},
    templateUrl: './property-history-dialog.html',
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButtonModule, DatePipe]
})
export class PropertyHistoryDialog {

    constructor(
        public dialogRef: MatDialogRef<PropertyHistoryDialog>,
        @Inject(MAT_DIALOG_DATA) public data: PropertyHistoryDialogData
    ) {}

    onClose(): void {
        this.dialogRef.close();
    }

}

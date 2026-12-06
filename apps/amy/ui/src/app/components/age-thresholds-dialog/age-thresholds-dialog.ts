import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogTitle} from '@angular/material/dialog';
import {AgeThresholdDays, AgeThresholds, AmyProjectApi, problemMessage} from '@app/services/amy-project-api';


export interface AgeThresholdsDialogData {
    projectId: string;
    /** The columns the Ageing chart plots, left to right. */
    columnNames: string[];
}


interface ColumnRow extends AgeThresholdDays {
    columnName: string;
}


/**
 * The Age thresholds of the project, as a matrix of plotted columns by level. A column with no stored row shows the
 * server's defaults; stored rows for columns that are not plotted are ignored.
 */
@Component({
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose, MatButtonModule],
    selector: 'app-age-thresholds-dialog',
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './age-thresholds-dialog.html',
})
export class AgeThresholdsDialog implements OnInit {


    protected readonly data = inject<AgeThresholdsDialogData>(MAT_DIALOG_DATA);


    private readonly api = inject(AmyProjectApi);


    private readonly loaded = signal<AgeThresholds | null>(null);


    protected readonly error = signal<string | null>(null);


    protected readonly rows = computed<ColumnRow[] | null>(() => {
        const loaded = this.loaded();
        if (loaded === null) {
            return null;
        }
        const stored = new Map(loaded.thresholds.map(t => [t.columnName, t]));
        return this.data.columnNames.map(columnName => ({...loaded.defaults, ...stored.get(columnName), columnName}));
    });


    ngOnInit(): void {
        this.api.ageThresholds(this.data.projectId).subscribe({
            next: thresholds => this.loaded.set(thresholds),
            error: e => this.error.set(problemMessage(e, 'The Age thresholds could not be loaded.')),
        });
    }


}

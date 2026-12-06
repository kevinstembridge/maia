import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {
    MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogRef, MatDialogTitle
} from '@angular/material/dialog';
import {AgeThresholds, AmyProjectApi, ColumnAgeThresholds, problemMessage} from '@app/services/amy-project-api';


export interface AgeThresholdsDialogData {
    projectId: string;
    /** The columns the Ageing chart plots, left to right. */
    columnNames: string[];
    /** Whether the user may change the thresholds; otherwise the cells are read-only and only Close is offered. */
    canEdit: boolean;
}


type Level = 'warning' | 'overdue' | 'critical';


interface ColumnRow {
    columnName: string;
    /** What the cells hold, as typed: a blank or invalid entry is kept so it can be shown and corrected. */
    text: Record<Level, string>;
}


/** The largest threshold in days; the server refuses more (AgeThresholdService.MAX_DAYS). */
const MAX_DAYS = 3650;


/** The whole days a cell holds, or null when it is blank or not a whole number from 1 to {@link MAX_DAYS}. */
function wholeDays(text: string): number | null {
    const trimmed = text.trim();
    return /^\d+$/.test(trimmed) && Number(trimmed) >= 1 && Number(trimmed) <= MAX_DAYS ? Number(trimmed) : null;
}


/**
 * The Age thresholds of the project, as a matrix of plotted columns by level. A column with no stored row shows the
 * server's defaults; stored rows for columns that are not plotted are ignored. Admins edit the cells and save the whole
 * matrix, which closes the dialog with what the server stored; the server refuses what this refuses too.
 */
@Component({
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose, MatButtonModule, MatFormFieldModule, MatInputModule],
    selector: 'app-age-thresholds-dialog',
    changeDetection: ChangeDetectionStrategy.OnPush,
    templateUrl: './age-thresholds-dialog.html',
    styles: `
        .cell-error { color: var(--mat-sys-error, #b3261e); font-size: 0.8em; }
        .days-field { width: 6.5rem; }
        td, th { padding: 4px 8px; text-align: left; vertical-align: top; }
        th[scope=row] { font-weight: 500; padding-top: 20px; }
    `,
})
export class AgeThresholdsDialog implements OnInit {


    protected readonly data = inject<AgeThresholdsDialogData>(MAT_DIALOG_DATA);


    private readonly api = inject(AmyProjectApi);


    private readonly ref = inject<MatDialogRef<AgeThresholdsDialog, AgeThresholds>>(MatDialogRef);


    protected readonly canEdit = this.data.canEdit;


    protected readonly levels: {key: Level, label: string}[] = [
        {key: 'warning', label: 'Warning'}, {key: 'overdue', label: 'Overdue'}, {key: 'critical', label: 'Critical'},
    ];


    private defaults: Record<Level, number> = {warning: 5, overdue: 10, critical: 15};


    protected readonly error = signal<string | null>(null);


    protected readonly saveError = signal<string | null>(null);


    protected readonly saving = signal(false);


    protected readonly rows = signal<ColumnRow[] | null>(null);


    protected readonly valid = computed(() => {
        const rows = this.rows();
        return rows !== null && rows.every(row =>
            this.levels.every(l => this.cellError(row, l.key) === null) && this.orderError(row) === null);
    });


    ngOnInit(): void {
        this.api.ageThresholds(this.data.projectId).subscribe({
            next: loaded => {
                const stored = new Map(loaded.thresholds.map(t => [t.columnName, t]));
                this.defaults = {warning: loaded.defaults.warningDays, overdue: loaded.defaults.overdueDays, critical: loaded.defaults.criticalDays};
                this.rows.set(this.data.columnNames.map(columnName => {
                    const t = stored.get(columnName);
                    return this.row(columnName, t?.warningDays ?? this.defaults.warning, t?.overdueDays ?? this.defaults.overdue, t?.criticalDays ?? this.defaults.critical);
                }));
            },
            error: e => this.error.set(problemMessage(e, 'The Age thresholds could not be loaded.')),
        });
    }


    protected edit(columnName: string, level: Level, text: string): void {
        this.rows.update(rows => rows?.map(r => r.columnName === columnName ? {...r, text: {...r.text, [level]: text}} : r) ?? null);
    }


    protected cellError(row: ColumnRow, level: Level): string | null {
        const text = row.text[level].trim();
        if (text === '') {
            return 'Required';
        }
        if (!/^\d+$/.test(text)) {
            return 'Whole number';
        }
        return Number(text) < 1 || Number(text) > MAX_DAYS ? `1 to ${MAX_DAYS}` : null;
    }


    /** Set only when all three cells are valid on their own but not strictly increasing. */
    protected orderError(row: ColumnRow): string | null {
        const [w, o, c] = [row.text.warning, row.text.overdue, row.text.critical].map(wholeDays);
        if (w === null || o === null || c === null) {
            return null;
        }
        return w < o && o < c ? null : 'Warning < Overdue < Critical';
    }


    /** Refills every cell with the defaults; nothing is saved until Save. */
    protected resetToDefaults(): void {
        const d = this.defaults;
        this.rows.update(rows => rows?.map(r => this.row(r.columnName, d.warning, d.overdue, d.critical)) ?? null);
    }


    protected save(): void {
        const rows = this.rows();
        if (rows === null || !this.valid()) {
            return;
        }
        const thresholds: ColumnAgeThresholds[] = rows.map(r => ({
            columnName: r.columnName,
            warningDays: Number(r.text.warning.trim()),
            overdueDays: Number(r.text.overdue.trim()),
            criticalDays: Number(r.text.critical.trim()),
        }));
        this.saving.set(true);
        this.saveError.set(null);
        this.api.saveAgeThresholds(this.data.projectId, thresholds).subscribe({
            next: saved => this.ref.close(saved),
            error: e => {
                this.saving.set(false);
                this.saveError.set(problemMessage(e, 'The Age thresholds could not be saved.'));
            },
        });
    }


    private row(columnName: string, warning: number, overdue: number, critical: number): ColumnRow {
        return {columnName, text: {warning: String(warning), overdue: String(overdue), critical: String(critical)}};
    }


}

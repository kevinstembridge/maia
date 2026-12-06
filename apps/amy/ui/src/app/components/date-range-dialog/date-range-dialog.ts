import {ChangeDetectionStrategy, Component, computed, inject, signal} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {FormControl, FormGroup, ReactiveFormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {
    MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogRef, MatDialogTitle
} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatRadioModule} from '@angular/material/radio';
import {DateTime} from 'luxon';
import {DATE_RANGE_PRESETS, DateRange, lastDays} from '@app/state/dashboard-date-range';


/** The dialog is opened with the range in force, and closes with the new one, or nothing when cancelled. */
export type DateRangeDialogData = DateRange;


/** Picks the completion-date range: a quick option, or custom dates. Apply needs a valid range; Cancel changes nothing. */
@Component({
    selector: 'app-date-range-dialog',
    imports: [
        MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose, MatButtonModule, MatDatepickerModule,
        MatFormFieldModule, MatRadioModule, ReactiveFormsModule,
    ],
    templateUrl: './date-range-dialog.html',
    styles: `
        .choices { display: flex; flex-direction: column; }
        .range-field { min-width: 18rem; margin-top: 0.5rem; }
        .chosen { margin: 0.5rem 0 0; color: var(--mat-sys-on-surface-variant); }
    `,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DateRangeDialog {


    private readonly ref = inject<MatDialogRef<DateRangeDialog, DateRange>>(MatDialogRef);


    private readonly current = inject<DateRangeDialogData>(MAT_DIALOG_DATA);


    protected readonly presets = DATE_RANGE_PRESETS;


    protected readonly range = new FormGroup({
        start: new FormControl<DateTime | null>(this.current.start),
        end: new FormControl<DateTime | null>(this.current.end),
    });


    private readonly value = toSignal(this.range.valueChanges, {initialValue: this.range.value});


    /** The quick option the range in force came from, else 'custom'. */
    protected readonly choice = signal<string>(this.current.presetKey ?? 'custom');


    protected readonly chosenText = computed(() => {
        const {start, end} = this.value();
        return start && end ? `${start.toLocaleString(DateTime.DATE_SHORT)} – ${end.toLocaleString(DateTime.DATE_SHORT)}` : '';
    });


    protected complete(): boolean {
        const {start, end} = this.value();
        return !!start && !!end && start.isValid && end.isValid && start <= end;
    }


    /** A preset fills in its dates; Custom keeps whatever the dates are now, to be edited. */
    protected choose(key: string): void {
        this.choice.set(key);
        const preset = DATE_RANGE_PRESETS.find(p => p.key === key);
        if (preset) {
            const {start, end} = lastDays(preset.days);
            this.range.setValue({start, end});
        }
    }


    protected apply(): void {
        const {start, end} = this.range.value;
        if (start && end) {
            this.ref.close({start, end, presetKey: this.choice() === 'custom' ? undefined : this.choice()});
        }
    }


}

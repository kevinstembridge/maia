import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {DateTime} from 'luxon';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogTitle} from '@angular/material/dialog';


/** A ticket a week counted, with the moment that counted it: finished for a non-bug, logged for a bug. */
export interface CorrectnessTicket {
    key: string;
    summary: string;
    url: string;
    /** ISO timestamp the ticket was counted at. */
    countedAt: string;
    /** [countedAt] as a date for display, in the browser's time zone. */
    countedLabel: string;
}


export interface CorrectnessWeekDialogData {
    /** The week's Monday for display, e.g. "1 Jun 2026". */
    label: string;
    percent: number;
    nonBugsFinished: CorrectnessTicket[];
    bugsLogged: CorrectnessTicket[];
}


/** Every ticket a Correctness week counted, in two groups, each oldest counted first then by key. */
@Component({
    selector: 'app-correctness-week-dialog',
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose, MatButtonModule],
    templateUrl: './correctness-week-dialog.html',
    styles: `
        .content { max-height: 60vh; overflow-y: auto; min-width: 28rem; }
        h3 { margin: 0.5rem 0 0.25rem; }
        ul { margin: 0; padding: 0; list-style: none; }
        li { display: flex; gap: 0.75rem; padding: 0.25rem 0; align-items: baseline; }
        .summary { flex: 1; }
        .date { color: var(--mat-sys-on-surface-variant); white-space: nowrap; }
    `,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CorrectnessWeekDialog {


    protected readonly week = inject<CorrectnessWeekDialogData>(MAT_DIALOG_DATA);


    protected readonly groups = [
        {key: 'non-bugs', heading: 'Non-bugs finished', tickets: this.sorted(this.week.nonBugsFinished)},
        {key: 'bugs', heading: 'Bugs logged', tickets: this.sorted(this.week.bugsLogged)},
    ];


    private sorted(tickets: CorrectnessTicket[]): CorrectnessTicket[] {
        // By the calendar day counted in the browser's time zone, not the moment: the dialog only shows the day
        const day = (t: CorrectnessTicket) => DateTime.fromISO(t.countedAt).toISODate()!;
        return [...tickets].sort((a, b) =>
            day(a).localeCompare(day(b)) || a.key.localeCompare(b.key, undefined, {numeric: true}));
    }


}

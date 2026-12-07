import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {DateTime} from 'luxon';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogTitle} from '@angular/material/dialog';


/** A ticket a week counted, with the moment that counted it, e.g. finished or logged. */
export interface WeekTicket {
    key: string;
    summary: string;
    url: string;
    /** ISO timestamp the ticket was counted at. */
    countedAt: string;
    /** [countedAt] as a date for display, in the browser's time zone. */
    countedLabel: string;
}


/** One heading's tickets in the dialog, e.g. "Bugs logged". */
export interface WeekTicketGroup {
    key: string;
    heading: string;
    tickets: WeekTicket[];
}


export interface WeekTicketsDialogData {
    /** The dialog's title, e.g. "Week of Jun 1, 2026 · 50%". */
    title: string;
    groups: WeekTicketGroup[];
}


/** The tickets a chart week counted, in groups, each oldest counted day first then by key. */
@Component({
    selector: 'app-week-tickets-dialog',
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose, MatButtonModule],
    templateUrl: './week-tickets-dialog.html',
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
export class WeekTicketsDialog {


    protected readonly week = inject<WeekTicketsDialogData>(MAT_DIALOG_DATA);


    protected readonly groups = this.week.groups.map(g => ({...g, tickets: this.sorted(g.tickets)}));


    private sorted(tickets: WeekTicket[]): WeekTicket[] {
        // By the calendar day counted in the browser's time zone, not the moment: the dialog only shows the day
        const day = (t: WeekTicket) => DateTime.fromISO(t.countedAt).toISODate()!;
        return [...tickets].sort((a, b) =>
            day(a).localeCompare(day(b)) || a.key.localeCompare(b.key, undefined, {numeric: true}));
    }


}

import {ChangeDetectionStrategy, Component, input, model} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {ProjectMarker} from '@app/services/amy-project-api';
import {ThroughputGrouping} from '@app/state/weekly-throughput';


/**
 * The options button of a card header whose options are the period it groups by, weekly or monthly, and, when [showReleases] is bound, whether to mark release dates (test id `<testIdPrefix>-releases`). Test ids are
 * `<testIdPrefix>-options`, `<testIdPrefix>-group-week` and `<testIdPrefix>-group-month`.
 */
@Component({
    selector: 'app-grouping-menu',
    imports: [MatButtonModule, MatIconModule, MatMenuModule],
    template: `
        <button mat-icon-button type="button" [matMenuTriggerFor]="menu" aria-label="Options" title="Options"
                [attr.data-testid]="testIdPrefix() + '-options'">
            <mat-icon>tune</mat-icon>
        </button>
        <mat-menu #menu="matMenu">
            <button mat-menu-item type="button" [matMenuTriggerFor]="groupingMenu" [attr.data-testid]="testIdPrefix() + '-group-by'">
                Group by
            </button>
            @if (showReleases() !== null) {
                <!-- Stopping the click keeps the menu open, as for the work item types -->
                <button mat-menu-item type="button" role="menuitemcheckbox" [attr.aria-checked]="showReleases()"
                        [attr.data-testid]="testIdPrefix() + '-releases'"
                        (click)="$event.stopPropagation(); showReleases.set(!showReleases())">
                    <mat-icon>{{ showReleases() ? 'check_box' : 'check_box_outline_blank' }}</mat-icon>
                    Release dates
                </button>
            }
            @if (markers() !== null) {
                <button mat-menu-item type="button" [matMenuTriggerFor]="markersMenu" [attr.data-testid]="testIdPrefix() + '-date-markers'">
                    Date markers
                </button>
            }
        </mat-menu>
        <mat-menu #markersMenu="matMenu">
            @for (marker of markers(); track marker.id) {
                <!-- Stopping the click keeps the menu open, so several markers can be toggled in one visit -->
                <button mat-menu-item type="button" role="menuitemcheckbox"
                        [attr.aria-checked]="chosenMarkers().has(marker.id)"
                        [attr.data-testid]="testIdPrefix() + '-marker'" [attr.data-marker]="marker.label"
                        (click)="$event.stopPropagation(); toggleMarker(marker.id)">
                    <mat-icon>{{ chosenMarkers().has(marker.id) ? 'check_box' : 'check_box_outline_blank' }}</mat-icon>
                    {{ marker.label }} · {{ marker.date }}
                </button>
            } @empty {
                <button mat-menu-item type="button" disabled [attr.data-testid]="testIdPrefix() + '-no-markers'">
                    No markers defined. A project admin adds them in the project settings.
                </button>
            }
        </mat-menu>
        <mat-menu #groupingMenu="matMenu">
            @for (option of groupings; track option.value) {
                <button mat-menu-item type="button" role="menuitemradio"
                        [attr.aria-checked]="grouping() === option.value"
                        [attr.data-testid]="testIdPrefix() + '-group-' + option.value"
                        (click)="grouping.set(option.value)">
                    <mat-icon>{{ grouping() === option.value ? 'radio_button_checked' : 'radio_button_unchecked' }}</mat-icon>
                    {{ option.label }}
                </button>
            }
        </mat-menu>
    `,
    styles: ':host {display: contents}',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GroupingMenu {

    readonly grouping = model.required<ThroughputGrouping>();

    /** Whether the card marks Jira release dates; leave unbound for a card without a date axis. */
    readonly showReleases = model<boolean | null>(null);

    /** The project's defined date markers; leave unbound for a card without a date axis. */
    readonly markers = input<ProjectMarker[] | null>(null);

    /** The ids of the defined markers the card shows. */
    readonly chosenMarkers = model<ReadonlySet<string>>(new Set());

    protected toggleMarker(id: string): void {
        const next = new Set(this.chosenMarkers());
        if (!next.delete(id)) {
            next.add(id);
        }
        this.chosenMarkers.set(next);
    }

    readonly testIdPrefix = input.required<string>();

    protected readonly groupings: {value: ThroughputGrouping, label: string}[] = [
        {value: 'week', label: 'Weekly'},
        {value: 'month', label: 'Monthly'},
    ];

}

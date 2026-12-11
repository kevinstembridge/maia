import {NgComponentOutlet} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, effect, inject, untracked} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {MatButtonModule} from '@angular/material/button';
import {MatDialog} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {DASHBOARD_CARDS} from './dashboard-cards';
import {DateRangeDialog, DateRangeDialogData} from '@app/components/date-range-dialog/date-range-dialog';
import {DashboardDateRange, DATE_RANGE_PRESETS, DateRange} from '@app/state/dashboard-date-range';
import {ProjectMarkersStore} from '@app/state/project-markers-store';
import {ProjectDataStore} from '@app/state/project-data-store';
import {DateTime} from 'luxon';
import {map} from 'rxjs';


/**
 * A project's dashboard: a header ("as of" time, refresh) over the chart cards. The data lives
 * in [ProjectDataStore], so coming back to a project in the same session does not call Jira again.
 */
@Component({
    selector: 'app-project-dashboard-page',
    imports: [
        MatButtonModule, MatIconModule, MatProgressBarModule, NgComponentOutlet, RouterLink,
    ],
    providers: [DashboardDateRange, ProjectMarkersStore],
    templateUrl: './project-dashboard-page.html',
    styleUrl: './project-dashboard-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectDashboardPage {


    protected readonly cards = DASHBOARD_CARDS;


    private readonly route = inject(ActivatedRoute);


    private readonly store = inject(ProjectDataStore);


    protected readonly dateRange = inject(DashboardDateRange);


    private readonly dialog = inject(MatDialog);


    private readonly markers = inject(ProjectMarkersStore);


    protected readonly projectId = toSignal(
        this.route.paramMap.pipe(map(params => params.get('id') ?? '')),
        {initialValue: this.route.snapshot.paramMap.get('id') ?? ''},
    );


    protected readonly entry = computed(() => this.store.projects()[this.projectId()] ?? this.store.entry(this.projectId()));


    protected readonly data = computed(() => this.entry().data);


    /** The range in the browser's locale short date format, for example "1/1/2020" in en-US. */
    protected readonly rangeFrom = computed(() => this.dateRange.selected().start.toLocaleString(DateTime.DATE_SHORT));


    /** The name of the quick option in force, such as "Last 4 weeks"; empty for custom dates. */
    protected readonly rangeLabel = computed(() =>
        DATE_RANGE_PRESETS.find(p => p.key === this.dateRange.selected().presetKey)?.label ?? ''
    );


    protected readonly rangeTo = computed(() => this.dateRange.selected().end.toLocaleString(DateTime.DATE_SHORT));


    protected readonly asOf = computed(() => {
        const fetchedAt = this.data()?.fetchedAt;
        return fetchedAt ? new Date(fetchedAt).toLocaleString() : '';
    });


    constructor() {

        effect(() => {
            const id = this.projectId();
            if (id) {
                // Only a change of project opens one; the store's own updates must not re-trigger a fetch
                untracked(() => {
                    this.store.open(id);
                    this.markers.load(id);
                    // Another project starts with the range remembered for it, else the default
                    this.dateRange.open(id);
                });
            }
        });

    }


    protected editDateRange(): void {
        this.dialog.open<DateRangeDialog, DateRangeDialogData, DateRange>(DateRangeDialog, {data: this.dateRange.selected()})
            .afterClosed().subscribe(range => {
                if (range) {
                    this.dateRange.set(range);
                }
            });
    }


    protected refresh(): void {
        this.store.refresh(this.projectId());
    }


    protected retry(): void {
        this.store.retry(this.projectId());
    }


}

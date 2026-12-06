import {NgComponentOutlet} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, effect, inject, untracked} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {DASHBOARD_CARDS} from './dashboard-cards';
import {ProjectDataStore} from '@app/state/project-data-store';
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
    templateUrl: './project-dashboard-page.html',
    styleUrl: './project-dashboard-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectDashboardPage {


    protected readonly cards = DASHBOARD_CARDS;


    private readonly route = inject(ActivatedRoute);


    private readonly store = inject(ProjectDataStore);


    protected readonly projectId = toSignal(
        this.route.paramMap.pipe(map(params => params.get('id') ?? '')),
        {initialValue: this.route.snapshot.paramMap.get('id') ?? ''},
    );


    protected readonly entry = computed(() => this.store.projects()[this.projectId()] ?? this.store.entry(this.projectId()));


    protected readonly data = computed(() => this.entry().data);


    protected readonly asOf = computed(() => {
        const fetchedAt = this.data()?.fetchedAt;
        return fetchedAt ? new Date(fetchedAt).toLocaleString() : '';
    });


    constructor() {

        effect(() => {
            const id = this.projectId();
            if (id) {
                // Only a change of project opens one; the store's own updates must not re-trigger a fetch
                untracked(() => this.store.open(id));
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

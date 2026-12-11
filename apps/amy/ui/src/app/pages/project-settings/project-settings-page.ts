import {HttpErrorResponse} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatSelectModule} from '@angular/material/select';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {
    AmyProjectApi,
    BoardColumns,
    JiraBoard,
    JiraFilter,
    problemMessage,
    ScopeSummary
} from '@app/services/amy-project-api';
import {JiraFilterPicker} from '@app/components/jira-filter-picker/jira-filter-picker';
import {ScopeSummaryCard} from '@app/components/scope-summary-card/scope-summary-card';
import {WorkflowRolesPicker} from '@app/components/workflow-roles-picker/workflow-roles-picker';
import {workflowRolesViolation} from '@app/state/workflow-roles';
import {ProjectAccessSection} from './project-access-section';
import {ProjectMarkersSection} from './project-markers-section';
import {ProjectDataStore} from '@app/state/project-data-store';
import {ProjectSelectionStore} from '@app/state/project-selection-store';
import {Observable} from 'rxjs';


/**
 * A project admin's page for one project. Its Details section is the creation form filled in with the stored values,
 * with the same Jira filter picker and live summary of the issues in scope. A stored Triage, Backlog or Done column that has left the board is flagged
 * rather than silently replaced.
 */
@Component({
    selector: 'app-project-settings-page',
    imports: [
        JiraFilterPicker, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, MatSelectModule, ProjectAccessSection, ProjectMarkersSection, RouterLink, ScopeSummaryCard, WorkflowRolesPicker
    ],
    templateUrl: './project-settings-page.html',
    styleUrl: './project-settings-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectSettingsPage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    private readonly store = inject(ProjectDataStore);


    private readonly projectSelection = inject(ProjectSelectionStore);


    protected readonly projectId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';


    protected readonly noAccess = signal(false);


    protected readonly ready = signal(false);


    protected readonly name = signal('');


    protected readonly selectedFilter = signal<JiraFilter | null>(null);


    protected readonly boards = signal<JiraBoard[]>([]);


    protected readonly boardId = signal<number | null>(null);


    protected readonly boardColumns = signal<BoardColumns | null>(null);


    protected readonly triageColumn = signal<string | null>(null);


    protected readonly backlogColumns = signal<string[]>([]);


    protected readonly doneColumn = signal<string | null>(null);


    protected readonly waitingColumns = signal<string[]>([]);


    protected readonly summary = signal<ScopeSummary | null>(null);


    protected readonly loading = signal(0);


    protected readonly saving = signal(false);


    protected readonly saved = signal(false);


    protected readonly confirmingDelete = signal(false);


    protected readonly error = signal<string | null>(null);


    protected readonly columnNames = computed(() => this.boardColumns()?.columns ?? []);


    // A stored column that the board no longer has
    protected readonly triageMissing = computed(() =>
        this.boardColumns() !== null && this.triageColumn() !== null && !this.columnNames().includes(this.triageColumn()!)
    );


    protected readonly missingBacklog = computed(() =>
        this.boardColumns() === null ? [] : this.backlogColumns().filter(column => !this.columnNames().includes(column))
    );


    protected readonly doneMissing = computed(() =>
        this.boardColumns() !== null && this.doneColumn() !== null && !this.columnNames().includes(this.doneColumn()!)
    );


    protected readonly canSave = computed(() =>
        this.boardColumns() !== null && this.boardId() !== null
        && this.name().trim().length > 0 && this.triageColumn() !== null && this.backlogColumns().length > 0 && this.doneColumn() !== null
        && !this.triageMissing() && this.missingBacklog().length === 0 && !this.doneMissing()
        && workflowRolesViolation(this.columnNames(), this.triageColumn(), this.backlogColumns(), this.doneColumn()) === null
        && !this.saving()
    );


    ngOnInit(): void {

        this.api.details(this.projectId).subscribe({
            next: details => {
                this.name.set(details.name);
                // Name, owner and JQL are Jira's, read just now; null when Jira cannot show the filter
                this.selectedFilter.set(details.jiraFilterId === null ? null : {
                    id: details.jiraFilterId,
                    name: details.jiraFilterName ?? details.jiraFilterId,
                    owner: details.jiraFilterOwner ?? '',
                    jql: details.jiraFilterJql ?? ''
                });
                this.boardId.set(details.boardId);
                this.triageColumn.set(details.triageColumn);
                this.backlogColumns.set(details.backlogColumns);
                this.doneColumn.set(details.doneColumn);
                this.waitingColumns.set(details.waitingColumns);
                this.ready.set(true);

                this.load(this.api.boards(), boards => this.boards.set(boards), 'The boards could not be loaded from Jira.');
                this.load(this.api.columns(details.boardId), columns => this.boardColumns.set(columns), 'The board\'s columns could not be loaded from Jira.');
                this.refreshSummary();
            },
            error: err => {
                // The server answers 404 for a project the user has no group for, as for one that does not exist
                if (err instanceof HttpErrorResponse && (err.status === 403 || err.status === 404)) {
                    this.noAccess.set(true);
                } else {
                    this.error.set(problemMessage(err, 'The project could not be loaded.'));
                }
            },
        });

    }


    protected onNameInput(value: string): void {
        this.name.set(value);
        this.saved.set(false);
    }


    protected onFilterChanged(filter: JiraFilter | null): void {

        this.selectedFilter.set(filter);
        this.saved.set(false);
        this.refreshSummary();

    }


    protected onBoardChanged(id: number): void {

        this.boardId.set(id);
        this.boardColumns.set(null);
        this.triageColumn.set(null);
        this.backlogColumns.set([]);
        this.doneColumn.set(null);
        this.waitingColumns.set([]);
        this.error.set(null);
        this.saved.set(false);

        this.load(this.api.columns(id), columns => this.boardColumns.set(columns), 'The board\'s columns could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onRolesChanged(): void {

        this.saved.set(false);

    }


    protected onSave(): void {

        this.saving.set(true);
        this.saved.set(false);
        this.error.set(null);

        this.api.update(this.projectId, {
            name: this.name().trim(),
            jiraFilterId: this.selectedFilter()?.id ?? null,
            boardId: this.boardId()!,
            triageColumn: this.triageColumn()!,
            backlogColumns: this.backlogColumns(),
            doneColumn: this.doneColumn()!,
            waitingColumns: this.waitingColumns(),
        }).subscribe({
            next: () => {
                // The dashboard holds data for the old settings, so it fetches afresh next time
                this.store.forget(this.projectId);
                // The Project selector in the header shows the project's name, so it must hear about a rename
                void this.projectSelection.load();
                this.saving.set(false);
                this.saved.set(true);
            },
            error: err => {
                this.error.set(problemMessage(err, 'The project could not be saved.'));
                this.saving.set(false);
            },
        });

    }


    protected askToDelete(): void {
        this.confirmingDelete.set(true);
    }


    protected cancelDelete(): void {
        this.confirmingDelete.set(false);
    }


    protected confirmDelete(): void {

        this.api.delete(this.projectId).subscribe({
            next: () => {
                this.store.forget(this.projectId);
                // The deleted project leaves the Project selector's list, and so is no longer the Selected project
                void this.projectSelection.load();
                this.router.navigate(['/projects']);
            },
            error: err => {
                this.confirmingDelete.set(false);
                this.error.set(problemMessage(err, 'The project could not be deleted.'));
            },
        });

    }


    private refreshSummary(): void {

        this.summary.set(null);
        this.load(
            this.api.scopeSummary(this.selectedFilter()?.id ?? null, this.boardId()),
            summary => this.summary.set(summary),
            'The work item counts could not be loaded from Jira.'
        );

    }


    private load<T>(request: Observable<T>, onResult: (value: T) => void, fallback: string): void {

        this.loading.update(n => n + 1);

        request.subscribe({
            next: value => {
                onResult(value);
                this.loading.update(n => n - 1);
            },
            error: err => {
                this.error.set(problemMessage(err, fallback));
                this.loading.update(n => n - 1);
            },
        });

    }


}

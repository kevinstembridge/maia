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
    problemMessage,
    ScopeSummary
} from '@app/services/amy-project-api';
import {ProjectAccessSection} from './project-access-section';
import {ProjectDataStore} from '@app/state/project-data-store';
import {Observable} from 'rxjs';


/**
 * A project admin's page for one project. Its Details section is the creation form filled in with the stored values,
 * with the same live summary of the issues in scope. A stored Start or Done column that has left the board is flagged
 * rather than silently replaced, and Jira keys that have left the allowlist are listed.
 */
@Component({
    selector: 'app-project-settings-page',
    imports: [
        MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, MatSelectModule, ProjectAccessSection, RouterLink
    ],
    templateUrl: './project-settings-page.html',
    styleUrl: './project-settings-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectSettingsPage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    private readonly store = inject(ProjectDataStore);


    protected readonly projectId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';


    protected readonly noAccess = signal(false);


    protected readonly ready = signal(false);


    protected readonly name = signal('');


    protected readonly allowedKeys = signal<string[]>([]);


    protected readonly jiraProjectKeys = signal<string[]>([]);


    protected readonly disallowedKeys = signal<string[]>([]);


    protected readonly jql = signal('');


    protected readonly boards = signal<JiraBoard[]>([]);


    protected readonly boardId = signal<number | null>(null);


    protected readonly boardColumns = signal<BoardColumns | null>(null);


    protected readonly startColumn = signal<string | null>(null);


    protected readonly doneColumn = signal<string | null>(null);


    protected readonly summary = signal<ScopeSummary | null>(null);


    protected readonly loading = signal(0);


    protected readonly saving = signal(false);


    protected readonly saved = signal(false);


    protected readonly confirmingDelete = signal(false);


    protected readonly error = signal<string | null>(null);


    protected readonly columnNames = computed(() => this.boardColumns()?.columns ?? []);


    // A stored column that the board no longer has
    protected readonly startMissing = computed(() =>
        this.boardColumns() !== null && this.startColumn() !== null && !this.columnNames().includes(this.startColumn()!)
    );


    protected readonly doneMissing = computed(() =>
        this.boardColumns() !== null && this.doneColumn() !== null && !this.columnNames().includes(this.doneColumn()!)
    );


    // Done must come after Start
    protected readonly doneOptions = computed(() => {
        const columns = this.columnNames();
        const start = columns.indexOf(this.startColumn() ?? '');
        return start < 0 ? columns : columns.slice(start + 1);
    });


    protected readonly canSave = computed(() =>
        this.boardColumns() !== null && this.boardId() !== null && this.jiraProjectKeys().length > 0
        && this.name().trim().length > 0 && this.startColumn() !== null && this.doneColumn() !== null
        && !this.startMissing() && !this.doneMissing() && !this.saving()
    );


    ngOnInit(): void {

        this.api.details(this.projectId).subscribe({
            next: details => {
                this.name.set(details.name);
                this.jql.set(details.jql ?? '');
                this.jiraProjectKeys.set(details.jiraProjectKeys);
                this.disallowedKeys.set(details.disallowedJiraProjectKeys);
                this.boardId.set(details.boardId);
                this.startColumn.set(details.startColumn);
                this.doneColumn.set(details.doneColumn);
                this.ready.set(true);

                this.api.allowlistedJiraProjects().subscribe({
                    next: keys => this.allowedKeys.set(keys),
                    error: err => this.error.set(problemMessage(err, 'The approved Jira projects could not be loaded.')),
                });

                if (details.jiraProjectKeys.length > 0) {
                    this.load(this.api.boards(details.jiraProjectKeys), boards => this.boards.set(boards), 'The boards could not be loaded from Jira.');
                    this.load(this.api.columns(details.boardId), columns => this.boardColumns.set(columns), 'The board\'s columns could not be loaded from Jira.');
                    this.refreshSummary();
                }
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


    protected onKeysChanged(keys: string[]): void {

        this.jiraProjectKeys.set(keys);
        this.boardId.set(null);
        this.boardColumns.set(null);
        this.startColumn.set(null);
        this.doneColumn.set(null);
        this.boards.set([]);
        this.error.set(null);
        this.saved.set(false);

        if (keys.length === 0) {
            this.summary.set(null);
            return;
        }

        this.load(this.api.boards(keys), boards => this.boards.set(boards), 'The boards could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onJqlChanged(value: string): void {

        this.jql.set(value);
        this.saved.set(false);
        this.refreshSummary();

    }


    protected onBoardChanged(id: number): void {

        this.boardId.set(id);
        this.boardColumns.set(null);
        this.startColumn.set(null);
        this.doneColumn.set(null);
        this.error.set(null);
        this.saved.set(false);

        this.load(this.api.columns(id), columns => {
            this.boardColumns.set(columns);
            this.startColumn.set(columns.defaultStartColumn);
        }, 'The board\'s columns could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onStartChanged(column: string): void {

        this.startColumn.set(column);
        this.saved.set(false);

        // A Done column that is no longer after Start is cleared
        if (!this.doneOptions().includes(this.doneColumn() ?? '')) {
            this.doneColumn.set(null);
        }

    }


    protected onDoneChanged(column: string): void {

        this.doneColumn.set(column);
        this.saved.set(false);

    }


    protected onSave(): void {

        this.saving.set(true);
        this.saved.set(false);
        this.error.set(null);

        this.api.update(this.projectId, {
            name: this.name().trim(),
            jiraProjectKeys: this.jiraProjectKeys(),
            jql: this.jql().trim() || null,
            boardId: this.boardId()!,
            startColumn: this.startColumn()!,
            doneColumn: this.doneColumn()!,
        }).subscribe({
            next: () => {
                // The dashboard holds data for the old settings, so it fetches afresh next time
                this.store.forget(this.projectId);
                this.disallowedKeys.set([]);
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
                this.router.navigate(['/projects']);
            },
            error: err => {
                this.confirmingDelete.set(false);
                this.error.set(problemMessage(err, 'The project could not be deleted.'));
            },
        });

    }


    private refreshSummary(): void {

        if (this.jiraProjectKeys().length === 0) {
            return;
        }

        this.summary.set(null);
        this.load(
            this.api.scopeSummary(this.jiraProjectKeys(), this.jql().trim() || null, this.boardId()),
            summary => this.summary.set(summary),
            'The issue counts could not be loaded from Jira.'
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

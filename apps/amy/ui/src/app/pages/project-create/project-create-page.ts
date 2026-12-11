import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatSelectModule} from '@angular/material/select';
import {Router, RouterLink} from '@angular/router';
import {
    AmyProjectApi,
    BoardColumns,
    JiraBoard,
    JiraFilter,
    problemMessage,
    ScopeSummary
} from '@app/services/amy-project-api';
import {JiraFilterPicker} from '@app/components/jira-filter-picker/jira-filter-picker';
import {workflowRolesViolation} from '@app/state/workflow-roles';
import {ScopeSummaryCard} from '@app/components/scope-summary-card/scope-summary-card';
import {WorkflowRolesPicker} from '@app/components/workflow-roles-picker/workflow-roles-picker';


/**
 * One page whose sections unlock in order: name; optional Jira filter and board; the Triage, Backlog and Done columns.
 * The summary beside the form counts the issues in scope and how many of them the board returns, so a wrong filter or
 * board shows before anything is saved.
 */
@Component({
    selector: 'app-project-create-page',
    imports: [
        JiraFilterPicker, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, MatSelectModule, RouterLink, ScopeSummaryCard, WorkflowRolesPicker
    ],
    templateUrl: './project-create-page.html',
    styleUrl: './project-create-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectCreatePage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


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


    protected readonly error = signal<string | null>(null);


    // Each section unlocks when the one before it is filled in
    protected readonly boardEnabled = computed(() => this.name().trim().length > 0 && this.boards().length > 0);


    protected readonly columnsEnabled = computed(() => this.boardEnabled() && this.boardId() !== null && this.boardColumns() !== null);


    protected readonly columnNames = computed(() => this.boardColumns()?.columns ?? []);


    // Nothing is pre-selected: all three roles are chosen, and the shared rule holds, before Save is possible
    protected readonly canSave = computed(() =>
        this.columnsEnabled() && this.triageColumn() !== null && this.backlogColumns().length > 0 && this.doneColumn() !== null
        && workflowRolesViolation(this.columnNames(), this.triageColumn(), this.backlogColumns(), this.doneColumn()) === null
        && !this.saving()
    );


    ngOnInit(): void {

        this.load(this.api.boards(), boards => this.boards.set(boards), 'The boards could not be loaded from Jira.');

    }


    protected onFilterChanged(filter: JiraFilter | null): void {

        this.selectedFilter.set(filter);
        this.refreshSummary();

    }


    protected onNameInput(value: string): void {
        this.name.set(value);
    }


    protected onBoardChanged(id: number): void {

        this.boardId.set(id);
        this.boardColumns.set(null);
        this.triageColumn.set(null);
        this.backlogColumns.set([]);
        this.doneColumn.set(null);
        this.waitingColumns.set([]);
        this.error.set(null);

        this.load(this.api.columns(id), columns => this.boardColumns.set(columns), 'The board\'s columns could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onSave(): void {

        this.saving.set(true);
        this.error.set(null);

        this.api.create({
            name: this.name().trim(),
            jiraFilterId: this.selectedFilter()?.id ?? null,
            boardId: this.boardId()!,
            triageColumn: this.triageColumn()!,
            backlogColumns: this.backlogColumns(),
            doneColumn: this.doneColumn()!,
            waitingColumns: this.waitingColumns(),
        }).subscribe({
            next: project => this.router.navigate(['/projects', project.id]),
            error: err => {
                this.error.set(problemMessage(err, 'The project could not be saved.'));
                this.saving.set(false);
            },
        });

    }


    private refreshSummary(): void {

        this.summary.set(null);

        if (this.boardId() === null && this.selectedFilter() === null) {
            return;
        }

        this.load(
            this.api.scopeSummary(this.selectedFilter()?.id ?? null, this.boardId()),
            summary => this.summary.set(summary),
            'The work item counts could not be loaded from Jira.'
        );

    }


    private load<T>(request: import('rxjs').Observable<T>, onResult: (value: T) => void, fallback: string): void {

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

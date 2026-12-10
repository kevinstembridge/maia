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
import {ScopeSummaryCard} from '@app/components/scope-summary-card/scope-summary-card';


/**
 * One page whose sections unlock in order: name; optional Jira filter and board; Start and Done columns.
 * The summary beside the form counts the issues in scope and how many of them the board returns, so a wrong filter or
 * board shows before anything is saved.
 */
@Component({
    selector: 'app-project-create-page',
    imports: [
        JiraFilterPicker, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, MatSelectModule, RouterLink, ScopeSummaryCard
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


    protected readonly startColumn = signal<string | null>(null);


    protected readonly doneColumn = signal<string | null>(null);


    protected readonly summary = signal<ScopeSummary | null>(null);


    protected readonly loading = signal(0);


    protected readonly saving = signal(false);


    protected readonly error = signal<string | null>(null);


    // Each section unlocks when the one before it is filled in
    protected readonly boardEnabled = computed(() => this.name().trim().length > 0 && this.boards().length > 0);


    protected readonly columnsEnabled = computed(() => this.boardEnabled() && this.boardId() !== null && this.boardColumns() !== null);


    // Done must come after Start
    protected readonly doneOptions = computed(() => {
        const columns = this.boardColumns()?.columns ?? [];
        const start = columns.indexOf(this.startColumn() ?? '');
        return start < 0 ? columns : columns.slice(start + 1);
    });


    protected readonly canSave = computed(() =>
        this.columnsEnabled() && this.startColumn() !== null && this.doneColumn() !== null && !this.saving()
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
        this.startColumn.set(null);
        this.doneColumn.set(null);
        this.error.set(null);

        this.load(this.api.columns(id), columns => {
            this.boardColumns.set(columns);
            this.startColumn.set(columns.defaultStartColumn);
        }, 'The board\'s columns could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onStartChanged(column: string): void {

        this.startColumn.set(column);

        // A Done column that is no longer after Start is cleared
        if (!this.doneOptions().includes(this.doneColumn() ?? '')) {
            this.doneColumn.set(null);
        }

    }


    protected onSave(): void {

        this.saving.set(true);
        this.error.set(null);

        this.api.create({
            name: this.name().trim(),
            jiraFilterId: this.selectedFilter()?.id ?? null,
            boardId: this.boardId()!,
            startColumn: this.startColumn()!,
            doneColumn: this.doneColumn()!,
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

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
    problemMessage,
    ScopeSummary
} from '@app/services/amy-project-api';


/**
 * One page whose sections unlock in order: name; Jira projects and optional JQL; board; Start and Done columns.
 * The summary beside the form counts the issues in scope and how many of them the board returns, so a wrong JQL or
 * board shows before anything is saved.
 */
@Component({
    selector: 'app-project-create-page',
    imports: [
        MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, MatSelectModule, RouterLink
    ],
    templateUrl: './project-create-page.html',
    styleUrl: './project-create-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectCreatePage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    protected readonly name = signal('');


    protected readonly allowedKeys = signal<string[]>([]);


    protected readonly jiraProjectKeys = signal<string[]>([]);


    protected readonly jql = signal('');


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
    protected readonly keysEnabled = computed(() => this.name().trim().length > 0);


    protected readonly boardEnabled = computed(() => this.keysEnabled() && this.jiraProjectKeys().length > 0);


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

        this.api.allowlistedJiraProjects().subscribe({
            next: keys => this.allowedKeys.set(keys),
            error: err => this.error.set(problemMessage(err, 'The approved Jira projects could not be loaded.')),
        });

    }


    protected onNameInput(value: string): void {
        this.name.set(value);
    }


    protected onKeysChanged(keys: string[]): void {

        this.jiraProjectKeys.set(keys);
        this.boardId.set(null);
        this.boardColumns.set(null);
        this.startColumn.set(null);
        this.doneColumn.set(null);
        this.boards.set([]);
        this.error.set(null);

        if (keys.length === 0) {
            this.summary.set(null);
            return;
        }

        this.load(this.api.boards(keys), boards => this.boards.set(boards), 'The boards could not be loaded from Jira.');
        this.refreshSummary();

    }


    protected onJqlChanged(value: string): void {

        this.jql.set(value);
        this.refreshSummary();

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
            jiraProjectKeys: this.jiraProjectKeys(),
            jql: this.jql().trim() || null,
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

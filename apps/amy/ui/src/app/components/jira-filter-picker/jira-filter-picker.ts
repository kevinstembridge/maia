import {HttpErrorResponse} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, inject, model, OnInit, signal} from '@angular/core';
import {MatAutocompleteModule} from '@angular/material/autocomplete';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {AmyProjectApi, JiraFilter} from '@app/services/amy-project-api';


/** "Jira could not be reached" (the server's title) with its reason, so an outage is not mistaken for an empty list. */
function failureMessage(error: unknown): string {

    const body = error instanceof HttpErrorResponse ? error.error : null;
    const title: string = body?.title ?? 'Jira could not be reached';
    const detail: string | undefined = body?.detail;

    return detail && detail !== title ? `${title}: ${detail}` : title;

}


/**
 * Search and choose one of Jira's saved filters, or none. Shared by the create page and the project settings page.
 * `selected` is two-way bound: null means no filter, so the board alone scopes the project. A filter chosen earlier
 * may arrive with an empty `jql` when Jira cannot show it now; the read-only JQL box then stays hidden.
 */
@Component({
    selector: 'app-jira-filter-picker',
    imports: [MatAutocompleteModule, MatButtonModule, MatFormFieldModule, MatInputModule],
    templateUrl: './jira-filter-picker.html',
    styleUrl: './jira-filter-picker.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JiraFilterPicker implements OnInit {


    private readonly api = inject(AmyProjectApi);


    readonly selected = model<JiraFilter | null>(null);


    protected readonly filters = signal<JiraFilter[]>([]);


    protected readonly search = signal('');


    protected readonly failed = signal<string | null>(null);


    ngOnInit(): void {

        this.search.set(this.selected()?.name ?? '');
        this.load(null);

    }


    protected onSearch(text: string): void {

        this.search.set(text);

        // Typing again drops the previous selection: the box now shows a search, not a choice
        if (this.selected() !== null && text !== this.selected()!.name) {
            this.selected.set(null);
        }

        this.load(text.trim() || null);

    }


    protected onSelected(filter: JiraFilter): void {

        this.search.set(filter.name);
        this.selected.set(filter);

    }


    protected clear(): void {

        this.search.set('');
        this.selected.set(null);
        this.load(null);

    }


    private load(name: string | null): void {

        this.failed.set(null);
        this.api.jiraFilters(name).subscribe({
            next: filters => this.filters.set(filters),
            error: err => {
                this.filters.set([]);
                this.failed.set(failureMessage(err));
            },
        });

    }


}

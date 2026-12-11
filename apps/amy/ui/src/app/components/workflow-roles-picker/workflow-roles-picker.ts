import {ChangeDetectionStrategy, Component, computed, effect, input, model} from '@angular/core';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelectModule} from '@angular/material/select';
import {workflowRolesViolation} from '@app/state/workflow-roles';


/**
 * Where a person marks the Triage, Backlog and Done columns of the bound board (ADR-0015). Nothing is pre-selected,
 * and a column taken by one role is not offered to another. The rule's message shows once all three roles are chosen.
 */
@Component({
    selector: 'app-workflow-roles-picker',
    imports: [MatFormFieldModule, MatSelectModule],
    templateUrl: './workflow-roles-picker.html',
    styleUrl: './workflow-roles-picker.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkflowRolesPicker {


    /** The board's columns that have statuses, in board order. */
    readonly columns = input.required<string[]>();


    readonly disabled = input(false);


    readonly triage = model<string | null>(null);


    readonly backlog = model<string[]>([]);


    readonly done = model<string | null>(null);


    /**
     * The Started columns marked as Waiting columns. Optional. A column that becomes the Triage, Backlog or Done
     * column silently loses its mark; a mark on a column the board no longer has is left alone.
     */
    readonly waiting = model<string[]>([]);


    /** Marks a role's field as holding a column the board no longer has. */
    readonly triageMissing = input(false);


    readonly backlogMissing = input(false);


    readonly doneMissing = input(false);


    protected readonly triageOptions = computed(() => this.offered(this.triage(), [...this.backlog(), ...(this.done() ? [this.done()!] : [])]));


    protected readonly backlogOptions = computed(() => this.offered(null, [...(this.triage() ? [this.triage()!] : []), ...(this.done() ? [this.done()!] : [])]));


    protected readonly doneOptions = computed(() => this.offered(this.done(), [...this.backlog(), ...(this.triage() ? [this.triage()!] : [])]));


    /** Only the Started columns: every column not taken by the Triage, Backlog or Done role. */
    protected readonly waitingOptions = computed(() => {
        const taken = [...this.backlog(), ...(this.triage() ? [this.triage()!] : []), ...(this.done() ? [this.done()!] : [])];
        return this.columns().filter(column => !taken.includes(column));
    });


    /** Why the chosen roles are refused, or null while they are acceptable or not all chosen. */
    readonly violation = computed(() => workflowRolesViolation(this.columns(), this.triage(), this.backlog(), this.done()));


    constructor() {

        effect(() => {
            const roleColumns = [...this.backlog(), ...(this.triage() ? [this.triage()!] : []), ...(this.done() ? [this.done()!] : [])];
            const current = this.waiting();
            const kept = current.filter(column => !roleColumns.includes(column));
            if (kept.length !== current.length) {
                this.waiting.set(kept);
            }
        });

    }


    private offered(own: string | null, takenByOthers: string[]): string[] {

        return this.columns().filter(column => !takenByOthers.includes(column) || column === own);

    }


}

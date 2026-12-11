import {ChangeDetectionStrategy, Component, computed, input, model} from '@angular/core';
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


    /** Marks a role's field as holding a column the board no longer has. */
    readonly triageMissing = input(false);


    readonly backlogMissing = input(false);


    readonly doneMissing = input(false);


    protected readonly triageOptions = computed(() => this.offered(this.triage(), [...this.backlog(), ...(this.done() ? [this.done()!] : [])]));


    protected readonly backlogOptions = computed(() => this.offered(null, [...(this.triage() ? [this.triage()!] : []), ...(this.done() ? [this.done()!] : [])]));


    protected readonly doneOptions = computed(() => this.offered(this.done(), [...this.backlog(), ...(this.triage() ? [this.triage()!] : [])]));


    /** Why the chosen roles are refused, or null while they are acceptable or not all chosen. */
    readonly violation = computed(() => workflowRolesViolation(this.columns(), this.triage(), this.backlog(), this.done()));


    private offered(own: string | null, takenByOthers: string[]): string[] {

        return this.columns().filter(column => !takenByOthers.includes(column) || column === own);

    }


}

import {ChangeDetectionStrategy, Component, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle} from '@angular/material/dialog';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {AmyProjectApi, AmyProjectSummary} from '@app/services/amy-project-api';


@Component({
    imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButtonModule],
    selector: 'app-my-permissions-dialog',
    changeDetection: ChangeDetectionStrategy.Eager,
    templateUrl: './my-permissions-dialog.html',
})
export class MyPermissionsDialog implements OnInit {


    private readonly dialogRef = inject(MatDialogRef<MyPermissionsDialog>);


    protected readonly currentUserStore = inject(CurrentUserStore);


    private readonly api = inject(AmyProjectApi);


    protected readonly projects = signal<AmyProjectSummary[]>([]);


    ngOnInit(): void {
        this.api.myProjects().subscribe({next: projects => this.projects.set(projects), error: () => this.projects.set([])});
    }


    protected close(): void {
        this.dialogRef.close();
    }


}

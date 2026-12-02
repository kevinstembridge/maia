import {HttpClient} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {Router} from '@angular/router';
import {AmyProjectApi, AmyProjectSummary, problemMessage} from '@app/services/amy-project-api';


interface GroupOption {
    id: string;
    name: string;
}


/** System admin: link any group to any project. */
@Component({
    selector: 'app-admin-link-create-page',
    imports: [MatButtonModule],
    templateUrl: './admin-link-create-page.html',
    styleUrl: './admin-create-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminLinkCreatePage implements OnInit {


    private readonly http = inject(HttpClient);


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    protected readonly groups = signal<GroupOption[]>([]);


    protected readonly projects = signal<AmyProjectSummary[]>([]);


    protected readonly groupId = signal('');


    protected readonly projectId = signal('');


    protected readonly error = signal<string | null>(null);


    ngOnInit(): void {

        this.http.get<GroupOption[]>('/api/user-group-blotter/find-all').subscribe({
            next: groups => this.groups.set([...groups].sort((a, b) => a.name.localeCompare(b.name))),
            error: err => this.error.set(problemMessage(err, 'The groups could not be loaded.')),
        });

        this.api.myProjects().subscribe({
            next: projects => this.projects.set([...projects].sort((a, b) => a.name.localeCompare(b.name))),
            error: err => this.error.set(problemMessage(err, 'The projects could not be loaded.')),
        });

    }


    protected save(): void {

        if (!this.projectId() || !this.groupId()) {
            return;
        }

        this.error.set(null);
        this.http.post('/api/group-project-link/create', {userGroup: this.groupId(), amyProject: this.projectId()}).subscribe({
            next: () => this.router.navigate(['/group-project-link-blotter']),
            error: err => this.error.set(problemMessage(err, 'The link could not be added.')),
        });

    }


    protected cancel(): void {
        this.router.navigate(['/group-project-link-blotter']);
    }


}

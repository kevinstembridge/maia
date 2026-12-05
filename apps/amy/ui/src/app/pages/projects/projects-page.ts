import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {Router, RouterLink} from '@angular/router';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {AmyProjectApi, AmyProjectSummary, problemMessage} from '@app/services/amy-project-api';


@Component({
    selector: 'app-projects-page',
    imports: [MatButtonModule, RouterLink],
    templateUrl: './projects-page.html',
    styleUrl: './projects-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectsPage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    private readonly currentUserStore = inject(CurrentUserStore);


    protected readonly loading = signal(true);


    protected readonly error = signal<string | null>(null);


    protected readonly projects = signal<AmyProjectSummary[]>([]);


    protected readonly isSystemAdmin = computed(() =>
        this.currentUserStore.currentUser()?.grantedAuthorities.includes(Authority.AMY_SYSADMIN) ?? false
    );


    ngOnInit(): void {

        this.api.myProjects().subscribe({
            next: projects => {
                // A user with exactly one project goes straight to it
                if (projects.length === 1) {
                    this.router.navigate(['/projects', projects[0].id], {replaceUrl: true});
                    return;
                }
                this.projects.set(projects);
                this.loading.set(false);
            },
            error: err => {
                this.error.set(problemMessage(err, 'The projects could not be loaded.'));
                this.loading.set(false);
            },
        });

    }


}

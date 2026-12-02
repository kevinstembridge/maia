import {ChangeDetectionStrategy, Component, inject, OnInit, signal} from '@angular/core';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {AmyProjectApi, AmyProjectSummary} from '@app/services/amy-project-api';


/** The project's dashboard route. The charts arrive with the dashboard ticket; for now it names the project. */
@Component({
    selector: 'app-project-dashboard-page',
    imports: [RouterLink],
    template: `
        <section class="page-content" data-page-id="project_dashboard">
            @if (project(); as p) {
                <h1 data-testid="project-name">{{ p.name }}</h1>
                <p>Jira projects: {{ p.jiraProjectKeys.join(', ') }}</p>
            } @else {
                <h1>Project</h1>
                <p>This project could not be found. <a routerLink="/projects">Back to projects</a></p>
            }
        </section>
    `,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectDashboardPage implements OnInit {


    private readonly api = inject(AmyProjectApi);


    private readonly route = inject(ActivatedRoute);


    protected readonly project = signal<AmyProjectSummary | null>(null);


    ngOnInit(): void {

        const id = this.route.snapshot.paramMap.get('id');

        this.api.myProjects().subscribe(projects => this.project.set(projects.find(p => p.id === id) ?? null));

    }


}

import {ChangeDetectionStrategy, Component} from '@angular/core';

@Component({
    selector: 'app-projects-page',
    templateUrl: './projects-page.html',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectsPage {}

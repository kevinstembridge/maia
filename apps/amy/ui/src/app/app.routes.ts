import {Routes} from '@angular/router';
import {AuthGuard} from '@app/gen-components/org/maiaframework/amy/auth-guard';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';


// The guard lets a user through when they hold any one of the route's authorities.
export const ANY_AMY_AUTHORITY = [Authority.AMY_SYSADMIN, Authority.AMY_PROJECT_VIEW, Authority.AMY_PROJECT_ADMIN];


export const routes: Routes = [
    {
        path: '',
        pathMatch: 'full',
        redirectTo: 'projects',
    },
    {
        path: 'login',
        loadComponent: () =>
            import('./pages/login/login-page').then(
                (m) => m.LoginPage,
            ),
    },
    {
        path: 'projects',
        canActivate: [AuthGuard],
        data: {authorities: ANY_AMY_AUTHORITY},
        loadComponent: () =>
            import('./pages/projects/projects-page').then(
                (m) => m.ProjectsPage,
            ),
    },
    {
        path: '**',
        redirectTo: 'projects',
    },
];

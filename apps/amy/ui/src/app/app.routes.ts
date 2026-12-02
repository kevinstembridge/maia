import {Routes} from '@angular/router';
import {AuthGuard} from '@app/gen-components/org/maiaframework/amy/auth-guard';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';
import {jiraProjectAllowlistEntryRoutes} from '@app/gen-components/org/maiaframework/amy/jira/jira-project-allowlist-entry-routes';
import {amyProjectRoutes} from '@app/gen-components/org/maiaframework/amy/project/amy-project-routes';
import {groupProjectLinkRoutes} from '@app/gen-components/org/maiaframework/amy/project/group-project-link-routes';
import {userGroupMembershipRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-group-membership-routes';
import {userGroupRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-group-routes';
import {userRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-routes';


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
        // The generated system admin screens. Each generated route names the authority it needs; the guard turns away
        // anyone not signed in (to the login page) or without it (to the home page).
        path: '',
        canActivateChild: [AuthGuard],
        children: [
            ...jiraProjectAllowlistEntryRoutes,
            ...amyProjectRoutes,
            ...groupProjectLinkRoutes,
            ...userGroupMembershipRoutes,
            ...userGroupRoutes,
            ...userRoutes,
        ],
    },
    {
        path: '**',
        redirectTo: 'projects',
    },
];

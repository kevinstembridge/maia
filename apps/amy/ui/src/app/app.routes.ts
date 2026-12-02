import {Routes} from '@angular/router';
import {AuthGuard} from '@app/gen-components/org/maiaframework/amy/auth-guard';
import {signedInGuard} from '@app/guards/signed-in.guard';
import {jiraProjectAllowlistEntryRoutes} from '@app/gen-components/org/maiaframework/amy/jira/jira-project-allowlist-entry-routes';
import {amyProjectRoutes} from '@app/gen-components/org/maiaframework/amy/project/amy-project-routes';
import {groupProjectLinkRoutes} from '@app/gen-components/org/maiaframework/amy/project/group-project-link-routes';
import {userGroupMembershipRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-group-membership-routes';
import {userGroupRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-group-routes';
import {featureToggleRoutes} from '@app/gen-components/org/maiaframework/toggles/feature-toggle-routes';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';
import {userRoutes} from '@app/gen-components/org/maiaframework/amy/user/user-routes';


const sysadminOnly = {authorities: [Authority.AMY_SYSADMIN]};


const adminRoutes: Routes = [
    {
        path: 'user-blotter',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-blotter-pages').then(m => m.AdminUserBlotterPage),
    },
    {
        path: 'user/invite',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-user-invite-page').then(m => m.AdminUserInvitePage),
    },
    {
        path: 'user-group-membership-blotter',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-blotter-pages').then(m => m.AdminMembershipBlotterPage),
    },
    {
        path: 'user-group-membership/create',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-membership-create-page').then(m => m.AdminMembershipCreatePage),
    },
    {
        path: 'group-project-link-blotter',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-blotter-pages').then(m => m.AdminLinkBlotterPage),
    },
    {
        path: 'group-project-link/create',
        data: sysadminOnly,
        loadComponent: () => import('./pages/admin/admin-link-create-page').then(m => m.AdminLinkCreatePage),
    },
];


// The project pages need only a signed-in user: the server decides which projects each user may reach.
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
        // Opened from the link in an invite or reset email: outside the signed-in area, like the login page.
        path: 'set-password',
        loadComponent: () =>
            import('./pages/set-password/set-password-page').then(
                (m) => m.SetPasswordPage,
            ),
    },
    {
        path: 'forgot-password',
        loadComponent: () =>
            import('./pages/forgot-password/forgot-password-page').then(
                (m) => m.ForgotPasswordPage,
            ),
    },
    {
        path: 'projects',
        canActivate: [signedInGuard],
        loadComponent: () =>
            import('./pages/projects/projects-page').then(
                (m) => m.ProjectsPage,
            ),
    },
    {
        path: 'projects/new',
        canActivate: [signedInGuard],
        loadComponent: () =>
            import('./pages/project-create/project-create-page').then(
                (m) => m.ProjectCreatePage,
            ),
    },
    {
        path: 'projects/:id/settings',
        canActivate: [signedInGuard],
        loadComponent: () =>
            import('./pages/project-settings/project-settings-page').then(
                (m) => m.ProjectSettingsPage,
            ),
    },
    {
        path: 'projects/:id',
        canActivate: [signedInGuard],
        loadComponent: () =>
            import('./pages/project-dashboard/project-dashboard-page').then(
                (m) => m.ProjectDashboardPage,
            ),
    },
    {
        // Maia's properties dashboard: the route is guarded by the properties read authority, not by AMY_SYSADMIN, and the
        // endpoints behind it check the same authority.
        path: 'properties',
        canActivate: [AuthGuard],
        data: {authorities: [Authority.MAIA_PROPS_READ]},
        loadComponent: () =>
            import('./pages/properties/properties-page').then(
                (m) => m.PropertiesPage,
            ),
    },
    {
        // Maia's feature toggles dashboard: guarded by the toggles read authority, and so are the endpoints behind it.
        path: 'toggles',
        canActivate: [AuthGuard],
        data: {authorities: [Authority.MAIA_TOGGLES_READ]},
        loadComponent: () =>
            import('./pages/toggles/toggles-page').then(
                (m) => m.TogglesPage,
            ),
    },
    {
        // The generated system admin screens. Each generated route names the authority it needs; the guard turns away
        // anyone not signed in (to the login page) or without it (to the home page).
        path: '',
        canActivateChild: [AuthGuard],
        children: [
            // Hand-written: the generated blotters with an Add button, and the create pages the generator cannot make.
            // Listed first so they win over the generated route of the same path.
            ...adminRoutes,
            ...jiraProjectAllowlistEntryRoutes,
            ...amyProjectRoutes,
            ...groupProjectLinkRoutes,
            ...userGroupMembershipRoutes,
            ...userGroupRoutes,
            ...userRoutes,
            // The toggle history page the dashboard links to; the route names MAIA_TOGGLES_READ and the guard enforces it.
            ...featureToggleRoutes,
        ],
    },
    {
        path: '**',
        redirectTo: 'projects',
    },
];

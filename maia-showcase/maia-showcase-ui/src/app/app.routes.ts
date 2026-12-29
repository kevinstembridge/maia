import {Routes} from '@angular/router';
import {airportVisitRoutes} from '@app/gen-components/org/maiaframework/showcase/selectable/airport-visit-routes';
import {allFieldTypesRoutes} from '@app/gen-components/org/maiaframework/showcase/all-field-types/all-field-types-routes';
import {bravoRoutes} from '@app/gen-components/org/maiaframework/showcase/join/bravo-routes';
import {charlieRoutes} from '@app/gen-components/org/maiaframework/showcase/join/charlie-routes';
import {compositePrimaryKeyRoutes} from '@app/gen-components/org/maiaframework/showcase/composite-pk/composite-primary-key-routes';
import {countryTripRoutes} from '@app/gen-components/org/maiaframework/showcase/selectable/country-trip-routes';
import {deltaRoutes} from '@app/gen-components/org/maiaframework/showcase/join/delta-routes';
import {leftManyRoutes} from '@app/gen-components/org/maiaframework/showcase/many-to-many/left-many-routes';
import {simpleRoutes} from '@app/gen-components/org/maiaframework/showcase/simple/simple-routes';
import {someVersionedRoutes} from '@app/gen-components/org/maiaframework/showcase/versioned/some-versioned-routes';
import {subtypeLinkCityRoutes} from '@app/gen-components/org/maiaframework/showcase/subtype-link/subtype-link-city-routes';
import {userRoutes} from '@app/gen-components/org/maiaframework/showcase/user/user-routes';
import {alphaRoutes} from '@app/gen-components/org/maiaframework/showcase/join/alpha-routes';
import {rightManyRoutes} from '@app/gen-components/org/maiaframework/showcase/many-to-many/right-many-routes';
import {featureToggleRoutes} from '@app/gen-components/org/maiaframework/toggles/feature-toggle-routes';
import {historySampleRoutes} from '@app/gen-components/org/maiaframework/showcase/history/history-sample-routes';
import {
    leftToRightComplexRoutes
} from '@app/gen-components/org/maiaframework/showcase/many-to-many/left-to-right-complex-routes';
import {
    leftToRightSimpleRoutes
} from '@app/gen-components/org/maiaframework/showcase/many-to-many/left-to-right-simple-routes';

export const routes: Routes = [
    {
        path: '',
        loadComponent: () =>
            import('./pages/home/home-page').then(
                (m) => m.HomePage,
            ),
    },
    ...airportVisitRoutes,
    ...allFieldTypesRoutes,
    ...alphaRoutes,
    ...bravoRoutes,
    ...charlieRoutes,
    ...compositePrimaryKeyRoutes,
    ...countryTripRoutes,
    ...deltaRoutes,
    ...featureToggleRoutes,
    ...historySampleRoutes,
    ...leftManyRoutes,
    ...leftToRightComplexRoutes,
    ...leftToRightSimpleRoutes,
    ...rightManyRoutes,
    ...simpleRoutes,
    ...someVersionedRoutes,
    ...subtypeLinkCityRoutes,
    ...userRoutes,
    {
        path: 'dialog-form',
        loadComponent: () =>
            import('./pages/dialog-form/dialog-form-page').then(
                (m) => m.DialogFormPage,
            ),
    },
    {
        path: 'login',
        loadComponent: () =>
            import('./pages/login/login-page').then(
                (m) => m.LoginPage,
            ),
    },
    {
        path: 'user-group-membership-blotter',
        loadComponent: () =>
            import('@app/pages/user-group-membership-blotter/user-group-membership-blotter-page').then(
                (m) => m.UserGroupMembershipBlotterPage,
            ),
    },
    {
        path: 'elastic-indices',
        loadComponent: () =>
            import('./pages/elastic-indices/elastic-indices-page').then(
                (m) => m.ElasticIndicesPage,
            ),
    },
    {
        path: 'jobs-dashboard',
        loadComponent: () =>
            import('./pages/jobs-dashboard/jobs-dashboard-page').then(
                (m) => m.JobsDashboardPage,
            ),
    },
    {
        path: 'jobs-history',
        loadComponent: () =>
            import('./pages/job-history/job-history-page').then(
                (m) => m.JobHistoryPage,
            ),
    },
    {
        path: 'toggles-dashboard',
        loadComponent: () =>
            import('./pages/toggles-dashboard/toggles-dashboard-page').then(
                (m) => m.TogglesDashboardPage,
            ),
    },
    {
        path: 'props-dashboard',
        loadComponent: () =>
            import('./pages/props-dashboard/props-dashboard-page').then(
                (m) => m.PropsDashboardPage,
            ),
    },
];

import {ChangeDetectionStrategy, Component, computed, effect, inject, signal} from '@angular/core';
import {NavigationEnd, Router, RouterLink, RouterOutlet} from '@angular/router';
import {MatToolbarModule} from '@angular/material/toolbar';
import {MatButtonModule} from '@angular/material/button';
import {MatDialog} from '@angular/material/dialog';
import {MatDividerModule} from '@angular/material/divider';
import {MatIconModule} from '@angular/material/icon';
import {MatMenu, MatMenuItem, MatMenuTrigger} from '@angular/material/menu';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';
import {AmyProjectApi, AmyProjectSummary} from './services/amy-project-api';
import {MyPermissionsDialog} from './components/my-permissions-dialog/my-permissions-dialog';

@Component({
    selector: 'app-root',
    imports: [RouterOutlet, RouterLink, MatToolbarModule, MatButtonModule, MatDividerModule, MatIconModule, MatMenu, MatMenuItem, MatMenuTrigger],
    templateUrl: './app.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './app.scss',
})
export class App {


    private readonly currentUserStore = inject(CurrentUserStore);


    private readonly authService = inject(AuthService);


    private readonly dialog = inject(MatDialog);


    private readonly router = inject(Router);


    protected readonly isLoggedIn = this.currentUserStore.isLoggedIn;


    protected readonly currentUser = this.currentUserStore.currentUser;


    // The Admin section is for system admins only; the endpoints behind it refuse everyone else regardless.
    protected readonly isSystemAdmin = computed(() =>
        this.currentUser()?.grantedAuthorities.includes(Authority.AMY_SYSADMIN) ?? false
    );


    // The Properties item follows the Maia properties read authority, which a system admin gets from the seeded group.
    protected readonly canViewProperties = computed(() =>
        this.currentUser()?.grantedAuthorities.includes(Authority.MAIA_PROPS_READ) ?? false
    );


    // The Feature toggles item follows the Maia toggles read authority, which a system admin gets from the seeded group.
    protected readonly canViewToggles = computed(() =>
        this.currentUser()?.grantedAuthorities.includes(Authority.MAIA_TOGGLES_READ) ?? false
    );


    private readonly projectApi = inject(AmyProjectApi);


    private readonly openProjectId = signal<string | null>(null);


    private readonly myProjects = signal<AmyProjectSummary[]>([]);


    /** The id of the open project while the user may administer it, otherwise null: that is when "Project settings" shows. */
    protected readonly settingsProjectId = computed(() => {
        const id = this.openProjectId();
        return id && this.isLoggedIn() && this.myProjects().some(p => p.id === id && p.canAdmin) ? id : null;
    });


    private wasLoggedIn = false;


    constructor() {

        // Which project is open is read from the address; whether the user may administer it comes from the Projects list
        this.router.events.subscribe(event => {
            if (event instanceof NavigationEnd) {
                const id = /^\/projects\/([0-9a-f-]{36})(\/|$|\?)/.exec(event.urlAfterRedirects)?.[1] ?? null;
                this.openProjectId.set(id);
                if (id && this.isLoggedIn()) {
                    this.projectApi.myProjects().subscribe({
                        next: projects => this.myProjects.set(projects),
                        error: () => this.myProjects.set([]),
                    });
                }
            }
        });

        // Signing out leaves the user on the page they were looking at, and the generated sign-out only navigates to
        // "/", which redirects straight back to that page, so go to the login page when the session ends.
        effect(() => {
            const loggedIn = this.isLoggedIn();
            if (this.wasLoggedIn && !loggedIn) {
                this.router.navigateByUrl('/login');
            }
            this.wasLoggedIn = loggedIn;
        });

    }


    protected signOut(): void {

        this.authService.logout();

    }


    protected openMyPermissions(): void {

        this.dialog.open(MyPermissionsDialog);

    }


}

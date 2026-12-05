import {ChangeDetectionStrategy, Component, computed, effect, inject, untracked} from '@angular/core';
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
import {ProjectSelectionStore} from './state/project-selection-store';
import {MyPermissionsDialog} from './components/my-permissions-dialog/my-permissions-dialog';


/** The id of the project whose page an address is, if any (not "new", which is no project's id). */
const projectIdOf = (url: string): string | null => /^\/projects\/([0-9a-f-]{36})(\/|$|\?)/.exec(url)?.[1] ?? null;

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


    private readonly selection = inject(ProjectSelectionStore);


    protected readonly projects = this.selection.sortedProjects;


    protected readonly selectedProject = this.selection.selectedProject;


    protected readonly selectedId = this.selection.selectedId;


    /** The id of the Selected project while the user may administer it, otherwise null: that is when "Project settings" shows. */
    protected readonly settingsProjectId = computed(() => {
        const project = this.selectedProject();
        return this.isLoggedIn() && project?.canAdmin ? project.id : null;
    });


    private wasLoggedIn = false;


    constructor() {

        // Opening any page of a project (deep link, reload, back button, the selector) makes that project the Selected project
        this.router.events.subscribe(event => {
            if (event instanceof NavigationEnd) {
                if (this.isLoggedIn()) {
                    this.selectProjectOf(event.urlAfterRedirects);
                }
            }
        });

        // The list loads on sign-in; signing out forgets it and the selection
        effect(() => {
            if (this.isLoggedIn()) {
                untracked(() => {
                    this.selection.load();
                    // A project page opened before the user was known to be signed in
                    this.selectProjectOf(this.router.url);
                });
            } else {
                untracked(() => this.selection.reset());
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


    /** Makes the project whose page the address is the Selected project; an address of no project changes nothing. */
    private selectProjectOf(url: string): void {

        const id = projectIdOf(url);
        if (id) {
            this.selection.select(id);
        }

    }


    protected chooseProject(id: string): void {

        this.router.navigate(['/projects', id]);

    }


    protected signOut(): void {

        this.authService.logout();

    }


    protected openMyPermissions(): void {

        this.dialog.open(MyPermissionsDialog);

    }


}

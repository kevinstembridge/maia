import {ChangeDetectionStrategy, Component, computed, effect, inject} from '@angular/core';
import {Router, RouterLink, RouterOutlet} from '@angular/router';
import {MatToolbarModule} from '@angular/material/toolbar';
import {MatButtonModule} from '@angular/material/button';
import {MatDialog} from '@angular/material/dialog';
import {MatDividerModule} from '@angular/material/divider';
import {MatIconModule} from '@angular/material/icon';
import {MatMenu, MatMenuItem, MatMenuTrigger} from '@angular/material/menu';
import {Authority} from '@app/gen-components/org/maiaframework/amy/Authority';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';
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


    private wasLoggedIn = false;


    constructor() {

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

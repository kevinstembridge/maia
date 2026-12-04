import {ChangeDetectionStrategy, Component, inject, isDevMode, OnInit, signal, viewChild} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {ActivatedRoute, Router} from '@angular/router';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';
import {LoginRequestDto} from '@app/gen-components/org/maiaframework/amy/LoginRequestDto';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {LoginForm} from '@app/gen-components/org/maiaframework/amy/login/login-form';


@Component({
    selector: 'app-login-page',
    imports: [LoginForm, MatButtonModule],
    templateUrl: './login-page.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './login-page.scss'
})
export class LoginPage implements OnInit {


    accountLocked = signal(false);


    badCredentials = signal(false);


    /** The users inserted by the V007 migration. The buttons that fill them in are shown only in a dev build. */
    protected readonly precannedUsers = isDevMode() ? [
        {label: 'Sysadmin', emailAddress: 'sysadmin@amy.local', password: 'amy_password'},
        {label: 'Plain user', emailAddress: 'user@amy.local', password: 'amy_password'},
    ] : [];


    private readonly loginForm = viewChild(LoginForm);


    private returnUrl = '/';


    private readonly currentUserStore = inject(CurrentUserStore);


    private readonly authService = inject(AuthService);


    private readonly router = inject(Router);


    private readonly route = inject(ActivatedRoute);


    ngOnInit(): void {

        this.returnUrl = this.route.snapshot.queryParams['return_url'] || '/';

        if (this.currentUserStore.isLoggedIn()) {
            this.router.navigateByUrl(this.returnUrl);
        }

    }


    protected fillCredentials(user: {emailAddress: string, password: string}): void {

        this.loginForm()?.dialogFormModel.set({emailAddress: user.emailAddress, password: user.password});

    }


    handleFormSubmission(loginRequestDto: LoginRequestDto) {

        this.accountLocked.set(false);
        this.badCredentials.set(false);

        this.authService.authenticate(loginRequestDto).subscribe({
            next: () => this.router.navigateByUrl(this.returnUrl),
            error: err => {
                this.accountLocked.set(err.errorCode === 'ACCOUNT_LOCKED');
                this.badCredentials.set(err.errorCode === 'BAD_CREDENTIALS');
            }
        });

    }


}

import {ChangeDetectionStrategy, Component, inject, OnInit, signal} from '@angular/core';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';
import {LoginRequestDto} from '@app/gen-components/org/maiaframework/amy/LoginRequestDto';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';
import {LoginForm} from '@app/gen-components/org/maiaframework/amy/login/login-form';


@Component({
    selector: 'app-login-page',
    imports: [LoginForm, RouterLink],
    templateUrl: './login-page.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './login-page.scss'
})
export class LoginPage implements OnInit {


    passwordSet = signal(false);


    accountLocked = signal(false);


    badCredentials = signal(false);


    private returnUrl = '/';


    private readonly currentUserStore = inject(CurrentUserStore);


    private readonly authService = inject(AuthService);


    private readonly router = inject(Router);


    private readonly route = inject(ActivatedRoute);


    ngOnInit(): void {

        this.passwordSet.set(this.route.snapshot.queryParams['password_set'] === '1');
        this.returnUrl = this.route.snapshot.queryParams['return_url'] || '/';

        if (this.currentUserStore.isLoggedIn()) {
            this.router.navigateByUrl(this.returnUrl);
        }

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

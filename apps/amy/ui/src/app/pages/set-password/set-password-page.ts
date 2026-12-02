import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {ActivatedRoute, Router} from '@angular/router';
import {problemMessage} from '@app/services/amy-project-api';


const MIN_LENGTH = 12;
const MAX_LENGTH = 128;


/**
 * Opened from the link in an invite (or reset) email. The token is read from the address, removed from it straight away
 * and kept only in memory; the server checks it before anything is shown. The rules here only mirror the server's.
 */
@Component({
    selector: 'app-set-password-page',
    imports: [MatButtonModule],
    templateUrl: './set-password-page.html',
    styleUrl: './set-password-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SetPasswordPage implements OnInit {


    private readonly http = inject(HttpClient);


    private readonly route = inject(ActivatedRoute);


    private readonly router = inject(Router);


    private token = '';


    protected readonly checking = signal(true);


    protected readonly invalidLink = signal(false);


    protected readonly emailAddress = signal('');


    protected readonly password = signal('');


    protected readonly confirmation = signal('');


    protected readonly saving = signal(false);


    protected readonly error = signal<string | null>(null);


    protected readonly mismatch = computed(() => this.confirmation().length > 0 && this.password() !== this.confirmation());


    protected readonly lengthOk = computed(() => this.password().length >= MIN_LENGTH && this.password().length <= MAX_LENGTH);


    protected readonly canSubmit = computed(() => this.lengthOk() && this.password() === this.confirmation() && !this.saving());


    protected readonly rules = `At least ${MIN_LENGTH} and at most ${MAX_LENGTH} characters, and not your email address or name.`;


    ngOnInit(): void {

        this.token = this.route.snapshot.queryParamMap.get('token') ?? '';

        // Take the token out of the address bar (history, screenshots, referrers) before doing anything else
        this.router.navigate([], {replaceUrl: true, queryParams: {}});

        if (!this.token) {
            this.checking.set(false);
            this.invalidLink.set(true);
            return;
        }

        this.http.post<{emailAddress: string}>('/api/amy/open/set-password/check', {token: this.token}).subscribe({
            next: details => {
                this.emailAddress.set(details.emailAddress);
                this.checking.set(false);
            },
            error: () => {
                this.invalidLink.set(true);
                this.checking.set(false);
            },
        });

    }


    protected save(): void {

        if (!this.canSubmit()) {
            return;
        }

        this.error.set(null);
        this.saving.set(true);

        this.http.post('/api/amy/open/set-password', {token: this.token, password: this.password()}).subscribe({
            next: () => this.router.navigate(['/login'], {queryParams: {password_set: '1'}}),
            error: (err: HttpErrorResponse) => {
                this.saving.set(false);
                if (err.status === 410) {
                    this.invalidLink.set(true);
                } else {
                    this.error.set(problemMessage(err, 'The password could not be set.'));
                }
            },
        });

    }


}

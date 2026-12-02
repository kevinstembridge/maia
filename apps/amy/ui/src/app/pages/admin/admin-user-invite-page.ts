import {HttpClient} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, inject, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {Router} from '@angular/router';
import {problemMessage} from '@app/services/amy-project-api';


/**
 * System admin: invite a person by name and email address. The set-password link is only ever emailed to the person; nothing
 * here, and no response, carries it.
 */
@Component({
    selector: 'app-admin-user-invite-page',
    imports: [MatButtonModule],
    templateUrl: './admin-user-invite-page.html',
    styleUrl: './admin-create-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminUserInvitePage {


    private readonly http = inject(HttpClient);


    private readonly router = inject(Router);


    protected readonly name = signal('');


    protected readonly email = signal('');


    protected readonly saving = signal(false);


    protected readonly error = signal<string | null>(null);


    protected save(): void {

        this.error.set(null);
        this.saving.set(true);

        this.http.post('/api/amy/admin/users/invite', {name: this.name(), emailAddress: this.email()}).subscribe({
            next: () => this.router.navigate(['/user-blotter']),
            error: err => {
                // A failed send still created the user, so keep the form locked: another submit would only be refused
                if (err.status !== 502) {
                    this.saving.set(false);
                }
                this.error.set(problemMessage(err, 'The invite could not be sent.'));
            },
        });

    }


    protected cancel(): void {
        this.router.navigate(['/user-blotter']);
    }


}

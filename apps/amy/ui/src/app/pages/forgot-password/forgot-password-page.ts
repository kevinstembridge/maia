import {HttpClient} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, inject, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {RouterLink} from '@angular/router';


/**
 * Asks for an email address and always shows the same reply, whatever was entered, so nothing reveals which addresses
 * have an account. A failed request shows the reply too: the person cannot tell anything from it either way.
 */
@Component({
    selector: 'app-forgot-password-page',
    imports: [MatButtonModule, RouterLink],
    templateUrl: './forgot-password-page.html',
    styleUrl: './forgot-password-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForgotPasswordPage {


    private readonly http = inject(HttpClient);


    protected readonly emailAddress = signal('');


    protected readonly sending = signal(false);


    protected readonly done = signal(false);


    protected readonly reply = "If that address has an account, we've sent a link";


    protected send(): void {

        if (this.sending() || !this.emailAddress().trim()) {
            return;
        }

        this.sending.set(true);

        const finished = () => {
            this.sending.set(false);
            this.done.set(true);
        };

        this.http.post('/api/amy/open/forgot-password', {emailAddress: this.emailAddress()}).subscribe({
            next: finished,
            error: finished,
        });

    }


}

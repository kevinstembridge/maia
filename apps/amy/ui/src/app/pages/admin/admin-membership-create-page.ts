import {HttpClient} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, inject, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {Router} from '@angular/router';
import {AmyProjectApi, problemMessage, UserMatch} from '@app/services/amy-project-api';


interface GroupOption {
    id: string;
    name: string;
}


/** System admin: add any user to any group. The server's last-admin rule does not apply to additions. */
@Component({
    selector: 'app-admin-membership-create-page',
    imports: [MatButtonModule],
    templateUrl: './admin-membership-create-page.html',
    styleUrl: './admin-create-page.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminMembershipCreatePage implements OnInit {


    private readonly http = inject(HttpClient);


    private readonly api = inject(AmyProjectApi);


    private readonly router = inject(Router);


    protected readonly groups = signal<GroupOption[]>([]);


    protected readonly groupId = signal('');


    protected readonly matches = signal<UserMatch[]>([]);


    protected readonly user = signal<UserMatch | null>(null);


    protected readonly error = signal<string | null>(null);


    ngOnInit(): void {

        this.http.get<GroupOption[]>('/api/user-group-blotter/find-all').subscribe({
            next: groups => this.groups.set([...groups].sort((a, b) => a.name.localeCompare(b.name))),
            error: err => this.error.set(problemMessage(err, 'The groups could not be loaded.')),
        });

    }


    protected onSearch(query: string): void {

        this.user.set(null);

        if (query.trim().length < 2) {
            this.matches.set([]);
            return;
        }

        this.api.searchUsers(query).subscribe({
            next: found => this.matches.set(found),
            error: err => this.error.set(problemMessage(err, 'Users could not be searched.')),
        });

    }


    protected choose(match: UserMatch): void {

        this.user.set(match);
        this.matches.set([]);

    }


    protected save(): void {

        const user = this.user();

        if (!user || !this.groupId()) {
            return;
        }

        this.error.set(null);
        this.http.post('/api/user-group-membership/create', {user: user.id, userGroup: this.groupId()}).subscribe({
            next: () => this.router.navigate(['/user-group-membership-blotter']),
            error: err => this.error.set(problemMessage(err, 'The membership could not be added.')),
        });

    }


    protected cancel(): void {
        this.router.navigate(['/user-group-membership-blotter']);
    }


}

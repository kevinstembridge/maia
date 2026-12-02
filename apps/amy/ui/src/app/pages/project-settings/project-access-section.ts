import {ChangeDetectionStrategy, Component, inject, input, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {AccessGroup, AmyProjectApi, GroupAuthority, problemMessage, UserMatch} from '@app/services/amy-project-api';
import {Observable} from 'rxjs';


/**
 * The Access section of a project's settings: the groups linked to the project, their authority and members. Groups
 * the signed-in user may not change (shared with other projects) are shown read-only. Every refusal, including the
 * last-admin rule, is shown with the server's own explanation.
 */
@Component({
    selector: 'app-project-access-section',
    imports: [MatButtonModule],
    templateUrl: './project-access-section.html',
    styleUrl: './project-access-section.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectAccessSection implements OnInit {


    private readonly api = inject(AmyProjectApi);


    readonly projectId = input.required<string>();


    protected readonly groups = signal<AccessGroup[]>([]);


    protected readonly error = signal<string | null>(null);


    protected readonly newGroupName = signal('');


    protected readonly newGroupAuthority = signal<GroupAuthority>('VIEW');


    /** The group whose "add member" search is open, with what was typed and found. */
    protected readonly searchGroup = signal<string | null>(null);


    protected readonly matches = signal<UserMatch[]>([]);


    ngOnInit(): void {

        this.reload();

    }


    protected onSearchInput(groupId: string, query: string): void {

        this.searchGroup.set(groupId);

        if (query.trim().length < 2) {
            this.matches.set([]);
            return;
        }

        this.api.searchUsers(query).subscribe({
            next: found => this.matches.set(found),
            error: err => this.error.set(problemMessage(err, 'Users could not be searched.')),
        });

    }


    protected add(group: AccessGroup, user: UserMatch): void {

        this.run(this.api.addMember(this.projectId(), group.id, user.id), () => {
            this.matches.set([]);
            this.searchGroup.set(null);
        });

    }


    protected removeMember(group: AccessGroup, membershipId: string): void {
        this.run(this.api.removeMember(this.projectId(), group.id, membershipId));
    }


    protected switchAuthority(group: AccessGroup, authority: string): void {
        this.run(this.api.setGroupAuthority(this.projectId(), group.id, authority as GroupAuthority));
    }


    protected removeGroup(group: AccessGroup): void {
        this.run(this.api.removeGroup(this.projectId(), group.id));
    }


    protected createGroup(): void {

        this.run(this.api.createGroup(this.projectId(), this.newGroupName(), this.newGroupAuthority()), () => this.newGroupName.set(''));

    }


    /** Runs a change, then shows the server's list again, which also reverts a select the server refused. */
    private run(request: Observable<unknown>, onDone: () => void = () => {}): void {

        this.error.set(null);

        request.subscribe({
            next: () => {
                onDone();
                this.reload();
            },
            error: err => {
                this.error.set(problemMessage(err, 'The change could not be saved.'));
                this.reload();
            },
        });

    }


    private reload(): void {

        this.api.access(this.projectId()).subscribe({
            next: groups => this.groups.set(groups),
            error: err => this.error.set(problemMessage(err, 'The access list could not be loaded.')),
        });

    }


}

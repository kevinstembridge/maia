import {HttpClient} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, computed, inject, signal, viewChild} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {RouterLink} from '@angular/router';
import {GroupProjectLinkBlotter} from '@app/gen-components/org/maiaframework/amy/project/group-project-link-blotter';
import {problemMessage} from '@app/services/amy-project-api';
import {UserBlotterRowDto} from '@app/gen-components/org/maiaframework/amy/user/UserBlotterRowDto';
import {UserState} from '@app/gen-components/org/maiaframework/amy/user/UserState';
import {UserBlotter} from '@app/gen-components/org/maiaframework/amy/user/user-blotter';
import {UserGroupMembershipBlotter} from '@app/gen-components/org/maiaframework/amy/user/user-group-membership-blotter';
import {PageLayout} from '@maia/maia-ui';


/**
 * The generated blotters with an "Add" button to the hand-written create pages. The generator cannot make a create
 * form for these join entities (it has no way to pick the two sides), so the button and the pages are hand-written.
 */
@Component({
    selector: 'app-admin-membership-blotter-page',
    imports: [PageLayout, UserGroupMembershipBlotter, MatButtonModule, RouterLink],
    template: `
        <maia-page-layout pageTitle="User Group Membership" dataPageId="user_group_membership_blotter">
            <div class="flex"><a mat-flat-button color="primary" class="ms-auto" routerLink="/user-group-membership/create">Add</a></div>
            <app-user-group-membership-blotter></app-user-group-membership-blotter>
        </maia-page-layout>`,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminMembershipBlotterPage {}


@Component({
    selector: 'app-admin-link-blotter-page',
    imports: [PageLayout, GroupProjectLinkBlotter, MatButtonModule, RouterLink],
    template: `
        <maia-page-layout pageTitle="Group Project Link" dataPageId="group_project_link_blotter">
            <div class="flex"><a mat-flat-button color="primary" class="ms-auto" routerLink="/group-project-link/create">Add</a></div>
            <app-group-project-link-blotter></app-group-project-link-blotter>
        </maia-page-layout>`,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminLinkBlotterPage {}


/**
 * The generated, searchable Users blotter. Accounts are made by inviting, so there is no generated create button. The
 * generator has no custom row actions, so Resend, Revoke and Send reset link act on the row last clicked and are offered only when that
 * row is in a state they apply to. Revoke and Deactivate ask for confirmation. No response or screen ever carries a set-password link.
 */
@Component({
    selector: 'app-admin-user-blotter-page',
    imports: [PageLayout, UserBlotter, MatButtonModule, RouterLink],
    template: `
        <maia-page-layout pageTitle="Users" dataPageId="user_blotter">
            <div class="flex gap-2">
                @if (isInvited()) {
                    <button mat-stroked-button type="button" data-testid="resend-invite" [disabled]="busy()" (click)="resend()">Resend invite</button>
                    <button mat-stroked-button type="button" color="warn" data-testid="revoke-invite" [disabled]="busy()" (click)="confirming.set('revoke')">Revoke invite</button>
                }
                @if (isActive()) {
                    <button mat-stroked-button type="button" data-testid="send-reset" [disabled]="busy()" (click)="sendReset()">Send reset link</button>
                }
                @if (canDeactivate()) {
                    <button mat-stroked-button type="button" color="warn" data-testid="deactivate-user" [disabled]="busy()" (click)="confirming.set('deactivate')">Deactivate</button>
                }
                <a mat-flat-button color="primary" class="ms-auto" routerLink="/user/invite">Invite user</a>
            </div>
            @if (inviteExpired()) {
                <p role="status" data-testid="invite-expired">The invite for {{ selected()?.emailAddress }} has expired. Their link no longer works; resend the invite to send a new one.</p>
            }
            @if (message()) {
                <p role="status" data-testid="user-action-message">{{ message() }}</p>
            }
            @if (error()) {
                <p role="alert" data-testid="user-action-error">{{ error() }}</p>
            }
            @if (confirming() === 'deactivate') {
                <div role="alertdialog" aria-label="Confirm deactivate" data-testid="deactivate-confirmation">
                    <p>Deactivate {{ selected()?.emailAddress }}? They will be signed out and unable to sign in. Their name and memberships are kept.</p>
                    <button mat-flat-button color="warn" type="button" data-testid="confirm-deactivate" (click)="deactivate()">Yes, deactivate</button>
                    <button mat-flat-button type="button" data-testid="cancel-deactivate" (click)="confirming.set(null)">Cancel</button>
                </div>
            }
            @if (confirming() === 'revoke') {
                <div role="alertdialog" aria-label="Confirm revoke" data-testid="revoke-confirmation">
                    <p>Revoke the invite for {{ selected()?.emailAddress }}? Their link will stop working. They stay invited and you can resend later.</p>
                    <button mat-flat-button color="warn" type="button" data-testid="confirm-revoke" (click)="revoke()">Yes, revoke invite</button>
                    <button mat-flat-button type="button" data-testid="cancel-revoke" (click)="confirming.set(null)">Cancel</button>
                </div>
            }
            <div (click)="refreshSelection()" (keyup)="refreshSelection()">
                <app-user-blotter></app-user-blotter>
            </div>
        </maia-page-layout>`,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminUserBlotterPage {


    private readonly http = inject(HttpClient);


    private readonly blotter = viewChild(UserBlotter);


    protected readonly selected = signal<UserBlotterRowDto | null>(null);


    protected readonly isInvited = computed(() => this.selected()?.state === UserState.INVITED);


    /** Derived when shown, never stored: an invite whose expiry has passed is not outstanding any more. */
    protected readonly inviteExpired = computed(() => {
        const row = this.selected();
        return row?.state === UserState.INVITED
            && !!row.inviteExpiresTimestamp
            && new Date(row.inviteExpiresTimestamp).getTime() <= Date.now();
    });


    protected readonly isActive = computed(() => this.selected()?.state === UserState.ACTIVE);


    protected readonly canDeactivate = computed(() => {
        const state = this.selected()?.state;
        return state === UserState.ACTIVE || state === UserState.INVITED;
    });


    protected readonly confirming = signal<'revoke' | 'deactivate' | null>(null);


    protected readonly busy = signal(false);


    protected readonly message = signal<string | null>(null);


    protected readonly error = signal<string | null>(null);


    protected refreshSelection(): void {

        // The generated blotter keeps its grid private; the focused row is the only thing read from it
        setTimeout(() => {
            const api = this.blotter()?.['gridApi'];
            const cell = api?.getFocusedCell();
            const row = cell ? api?.getDisplayedRowAtIndex(cell.rowIndex)?.data : undefined;
            this.selected.set(row ?? null);
        });

    }


    protected resend(): void {
        this.act('resend-invite', 'Invite sent.', 'The invite could not be sent.');
    }


    protected revoke(): void {
        this.confirming.set(null);
        this.act('revoke-invite', 'Invite revoked.', 'The invite could not be revoked.');
    }


    protected sendReset(): void {
        this.act('send-reset', 'Reset link sent.', 'The reset link could not be sent.');
    }


    protected deactivate(): void {
        this.confirming.set(null);
        this.act('deactivate', 'User deactivated.', 'The user could not be deactivated.');
    }


    private act(action: string, done: string, failed: string): void {

        const user = this.selected();
        if (!user) {
            return;
        }

        this.message.set(null);
        this.error.set(null);
        this.busy.set(true);

        this.http.post(`/api/amy/admin/users/${user.id}/${action}`, {}).subscribe({
            next: () => {
                this.busy.set(false);
                this.message.set(done);
                this.blotter()?.reapplyFilters();
            },
            error: err => {
                this.busy.set(false);
                this.error.set(problemMessage(err, failed));
            },
        });

    }


}

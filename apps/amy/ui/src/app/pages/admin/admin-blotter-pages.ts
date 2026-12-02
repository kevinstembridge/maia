import {ChangeDetectionStrategy, Component} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {RouterLink} from '@angular/router';
import {GroupProjectLinkBlotter} from '@app/gen-components/org/maiaframework/amy/project/group-project-link-blotter';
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


/** The generated, searchable Users blotter. Accounts are made by inviting, so there is no generated create button. */
@Component({
    selector: 'app-admin-user-blotter-page',
    imports: [PageLayout, UserBlotter, MatButtonModule, RouterLink],
    template: `
        <maia-page-layout pageTitle="Users" dataPageId="user_blotter">
            <div class="flex"><a mat-flat-button color="primary" class="ms-auto" routerLink="/user/invite">Invite user</a></div>
            <app-user-blotter></app-user-blotter>
        </maia-page-layout>`,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminUserBlotterPage {}

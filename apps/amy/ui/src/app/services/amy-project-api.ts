import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';


export interface JiraBoard {
    id: number;
    name: string;
    type: string;
}


export interface JiraFilter {
    id: string;
    name: string;
    owner: string;
    jql: string;
}


export interface BoardColumns {
    columns: string[];
    defaultStartColumn: string | null;
}


export interface ScopeSummary {
    issuesInScope: number;
    issuesOnBoard: number | null;
    /** The filter's JQL says currentUser(): it resolves to amy's Jira account, not the person using amy. */
    usesCurrentUser: boolean;
}


export interface AmyProjectSummary {
    id: string;
    name: string;
    /** Whether the signed-in user may administer the project (otherwise they may only view it). */
    canAdmin: boolean;
    jiraFilterId: string | null;
    /** The filter's name in Jira now; null when there is none or Jira no longer shows it. */
    jiraFilterName: string | null;
}


export interface NewAmyProject {
    name: string;
    /** The old typed JQL: the update path only (removed with ticket 06); create ignores it. */
    jql?: string | null;
    jiraFilterId?: string | null;
    boardId: number;
    startColumn: string;
    doneColumn: string;
}


/** A project as stored, for the settings page. */
export interface AmyProjectDetails {
    id: string;
    name: string;
    jql: string | null;
    jiraFilterId: string | null;
    jiraFilterName: string | null;
    boardId: number;
    startColumn: string;
    doneColumn: string;
}


export interface ChartColumn {
    name: string;
    hasStatuses: boolean;
}


export interface ChartIssue {
    key: string;
    summary: string;
    issueType: string;
    url: string;
    column: string | null;
    onBoard: boolean;
    enteredCurrentColumnAt: string | null;
    enteredStartOrLaterAt: string | null;
    enteredDoneOrLaterAt: string | null;
    /** Whether the issue was ever in a column from Start up to, but not including, Done. */
    everInProgress: boolean;
}


/** What the charts are drawn from; mirrors the backend's versioned chart data. */
export interface ChartData {
    version: number;
    projectId: string;
    projectName: string;
    fetchedAt: string;
    columns: ChartColumn[];
    startColumn: string;
    doneColumn: string;
    issues: ChartIssue[];
    unmappedIssueCount: number;
    excludedByBoardCount: number;
    /** Issues now done that never spent time in progress. */
    neverInProgressCount: number;
}


export type GroupAuthority = 'VIEW' | 'ADMIN';


export interface AccessMember {
    membershipId: string;
    userId: string;
    name: string;
    email: string;
}


/** A group linked to the project. `editable` is false when only a system admin may change it. */
export interface AccessGroup {
    id: string;
    name: string;
    authority: GroupAuthority;
    members: AccessMember[];
    linkedToOtherProjects: boolean;
    editable: boolean;
    /** The group carries the system admin authority, so its members can administer every project (read-only for project admins). */
    systemAdminGroup?: boolean;
}


export interface UserMatch {
    id: string;
    name: string;
    email: string;
}


/** The server's explanation of a refusal or a Jira failure: the `detail` of its problem response. */
export function problemMessage(error: unknown, fallback: string): string {

    if (error instanceof HttpErrorResponse && error.error?.detail) {
        return error.error.detail;
    }

    return fallback;

}


@Injectable({providedIn: 'root'})
export class AmyProjectApi {


    private readonly http = inject(HttpClient);


    boards(): Observable<JiraBoard[]> {
        return this.http.get<JiraBoard[]>('/api/amy/boards');
    }


    jiraFilters(name: string | null): Observable<JiraFilter[]> {
        const params: Record<string, string> = name ? {name} : {};
        return this.http.get<JiraFilter[]>('/api/amy/jira-filters', {params});
    }


    columns(boardId: number): Observable<BoardColumns> {
        return this.http.get<BoardColumns>(`/api/amy/boards/${boardId}/columns`);
    }


    /** [jql] is the old typed JQL, still sent by the settings page until ticket 06. */
    scopeSummary(jiraFilterId: string | null, boardId: number | null, jql: string | null = null): Observable<ScopeSummary> {
        return this.http.post<ScopeSummary>('/api/amy/projects/scope-summary', {jiraFilterId, boardId, jql});
    }


    create(project: NewAmyProject): Observable<AmyProjectSummary> {
        return this.http.post<AmyProjectSummary>('/api/amy/projects', project);
    }


    details(projectId: string): Observable<AmyProjectDetails> {
        return this.http.get<AmyProjectDetails>(`/api/amy/projects/${projectId}`);
    }


    update(projectId: string, project: NewAmyProject): Observable<AmyProjectSummary> {
        return this.http.put<AmyProjectSummary>(`/api/amy/projects/${projectId}`, project);
    }


    delete(projectId: string): Observable<void> {
        return this.http.delete<void>(`/api/amy/projects/${projectId}`);
    }


    access(projectId: string): Observable<AccessGroup[]> {
        return this.http.get<AccessGroup[]>(`/api/amy/projects/${projectId}/access`);
    }


    createGroup(projectId: string, name: string, authority: GroupAuthority): Observable<AccessGroup> {
        return this.http.post<AccessGroup>(`/api/amy/projects/${projectId}/groups`, {name, authority});
    }


    setGroupAuthority(projectId: string, groupId: string, authority: GroupAuthority): Observable<void> {
        return this.http.put<void>(`/api/amy/projects/${projectId}/groups/${groupId}/authority`, {authority});
    }


    removeGroup(projectId: string, groupId: string): Observable<void> {
        return this.http.delete<void>(`/api/amy/projects/${projectId}/groups/${groupId}`);
    }


    addMember(projectId: string, groupId: string, userId: string): Observable<void> {
        return this.http.post<void>(`/api/amy/projects/${projectId}/groups/${groupId}/members`, {userId});
    }


    removeMember(projectId: string, groupId: string, membershipId: string): Observable<void> {
        return this.http.delete<void>(`/api/amy/projects/${projectId}/groups/${groupId}/members/${membershipId}`);
    }


    searchUsers(query: string): Observable<UserMatch[]> {
        return this.http.get<UserMatch[]>('/api/amy/users/search', {params: {q: query}});
    }


    chartData(projectId: string): Observable<ChartData> {
        return this.http.get<ChartData>(`/api/amy/projects/${projectId}/chart-data`);
    }


    myProjects(): Observable<AmyProjectSummary[]> {
        return this.http.get<AmyProjectSummary[]>('/api/amy/projects');
    }


}

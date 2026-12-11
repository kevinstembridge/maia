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
}


export interface NewAmyProject {
    name: string;
    jiraFilterId?: string | null;
    boardId: number;
    triageColumn: string;
    backlogColumns: string[];
    doneColumn: string;
    /** The Started columns marked as Waiting columns; optional. */
    waitingColumns?: string[];
}


/** A project as stored, for the settings page. */
export interface AmyProjectDetails {
    id: string;
    name: string;
    jiraFilterId: string | null;
    /** The filter's name, owner and JQL in Jira now; each null when there is no filter or Jira cannot show it. */
    jiraFilterName: string | null;
    jiraFilterOwner: string | null;
    jiraFilterJql: string | null;
    boardId: number;
    triageColumn: string;
    backlogColumns: string[];
    doneColumn: string;
    /** The Waiting columns as stored; may name columns the board no longer has. */
    waitingColumns: string[];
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
    /** First entry into any Backlog column; null if it never was in one. */
    enteredBacklogAt?: string | null;
    /** First entry into any Started column or the Done column: where Cycle time starts. */
    enteredStartedOrDoneAt: string | null;
    /** The most recent entry into the Done column, when the issue is there now. */
    enteredDoneAt: string | null;
    /** When Jira created the issue (ISO). */
    createdAt: string;
    /** Every visit to a board column, in order (version 6). */
    columnVisits: ChartColumnVisit[];
}


/** One stay in a board column; leftAt is null while the issue is still there. */
export interface ChartColumnVisit {
    column: string;
    enteredAt: string;
    leftAt: string | null;
}


/** What the charts are drawn from; mirrors the backend's versioned chart data. */
export interface ChartData {
    version: number;
    projectId: string;
    projectName: string;
    fetchedAt: string;
    columns: ChartColumn[];
    triageColumn: string;
    /** The Backlog columns still on the board. */
    backlogColumns: string[];
    /** Backlog columns the project holds that the board no longer has. */
    missingBacklogColumns: string[];
    doneColumn: string;
    /** The Started columns the project marked as waiting columns; empty when none (version 6). */
    waitingColumns: string[];
    issues: ChartIssue[];
    unmappedIssueCount: number;
    excludedByBoardCount: number;
    /** The board's dated releases, earliest first. */
    releases: ChartRelease[];
}


/** A Jira release (version) with a date. */
export interface ChartRelease {
    name: string;
    /** The release date, a yyyy-MM-dd calendar date. */
    releaseDate: string;
    released: boolean;
}


/** The three Age thresholds of one board column, each the Age in whole days at which that level starts. */
export interface AgeThresholdDays {
    warningDays: number;
    overdueDays: number;
    criticalDays: number;
}


export interface ColumnAgeThresholds extends AgeThresholdDays {
    columnName: string;
}


/** What is stored for a project plus the server's defaults, for any column with no stored row. */
export interface AgeThresholds {
    thresholds: ColumnAgeThresholds[];
    defaults: AgeThresholdDays;
}


/** A date with a label that a project admin defined, to mark on the project's charts. */
export interface ProjectMarker {
    id: string;
    /** A yyyy-MM-dd calendar date. */
    date: string;
    label: string;
}


/** A marker as it is saved: the whole set replaces what is stored. */
export interface ProjectMarkerInput {
    date: string;
    label: string;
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


    scopeSummary(jiraFilterId: string | null, boardId: number | null): Observable<ScopeSummary> {
        return this.http.post<ScopeSummary>('/api/amy/projects/scope-summary', {jiraFilterId, boardId});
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


    ageThresholds(projectId: string): Observable<AgeThresholds> {
        return this.http.get<AgeThresholds>(`/api/amy/projects/${projectId}/age-thresholds`);
    }


    /** Replaces the project's whole set of Age thresholds with the matrix, and returns what is now stored. */
    saveAgeThresholds(projectId: string, thresholds: ColumnAgeThresholds[]): Observable<AgeThresholds> {
        return this.http.put<AgeThresholds>(`/api/amy/projects/${projectId}/age-thresholds`, {thresholds});
    }


    projectMarkers(projectId: string): Observable<{markers: ProjectMarker[]}> {
        return this.http.get<{markers: ProjectMarker[]}>(`/api/amy/projects/${projectId}/markers`);
    }


    /** Replaces the project's whole set of markers, and returns what is now stored. */
    saveProjectMarkers(projectId: string, markers: ProjectMarkerInput[]): Observable<{markers: ProjectMarker[]}> {
        return this.http.put<{markers: ProjectMarker[]}>(`/api/amy/projects/${projectId}/markers`, {markers});
    }


    myProjects(): Observable<AmyProjectSummary[]> {
        return this.http.get<AmyProjectSummary[]>('/api/amy/projects');
    }


}

import {HttpErrorResponse} from '@angular/common/http';
import {inject} from '@angular/core';
import {patchState, signalStore, withMethods, withState} from '@ngrx/signals';
import {AmyProjectApi, ChartData, problemMessage} from '@app/services/amy-project-api';
import {firstValueFrom} from 'rxjs';


/** Everything the dashboard knows about one Amy project this session. */
export interface ProjectEntry {
    /** The last good data. Kept on screen while a refresh runs or after a refresh fails. */
    data: ChartData | null;
    /** True during the first load, when there is nothing to show yet. */
    loading: boolean;
    /** True during a refresh; the old data stays on screen. */
    refreshing: boolean;
    /** Why the first load failed (nothing to show, so the page offers a retry). */
    loadError: string | null;
    /** Why the last refresh failed (the old data is still shown, under a banner). */
    refreshError: string | null;
    /** The server refused this user: no data is kept and the page says so. */
    noAccess: boolean;
}


/** The ChartData version this build reads; held data from an older one lacks fields the charts need. */
export const CHART_DATA_VERSION = 5;


const EMPTY: ProjectEntry = {data: null, loading: false, refreshing: false, loadError: null, refreshError: null, noAccess: false};


interface ProjectDataState {
    projects: Record<string, ProjectEntry>;
}


/**
 * The chart data for each Amy project the user has opened, kept for the session (ADR-0009). The first visit to a
 * project fetches; later visits reuse what is here, so Jira is only called on first load and on refresh. A refresh is
 * a full pull that replaces the data in one step, and never empties the screen if it fails.
 */
export const ProjectDataStore = signalStore(
    {providedIn: 'root'},
    withState<ProjectDataState>({projects: {}}),
    withMethods((store, api = inject(AmyProjectApi)) => {

        const update = (id: string, change: Partial<ProjectEntry>) => {
            patchState(store, state => ({
                projects: {...state.projects, [id]: {...(state.projects[id] ?? EMPTY), ...change}},
            }));
        };

        // The server answers 404 for a project the user has no group for, exactly as for one that does not exist
        const isForbidden = (error: unknown) => error instanceof HttpErrorResponse && (error.status === 403 || error.status === 404);

        const dropForbidden = (id: string) => {
            patchState(store, state => ({projects: {...state.projects, [id]: {...EMPTY, noAccess: true}}}));
        };

        const firstLoad = async (id: string) => {
            update(id, {loading: true, loadError: null, noAccess: false});
            try {
                const data = await firstValueFrom(api.chartData(id));
                update(id, {data, loading: false});
            } catch (error) {
                if (isForbidden(error)) {
                    dropForbidden(id);
                } else {
                    update(id, {loading: false, loadError: problemMessage(error, 'The project could not be loaded.')});
                }
            }
        };

        return {

            /** Drops what is held for a project (its details changed or it was deleted), so the next visit fetches afresh. */
            forget(id: string): void {
                patchState(store, state => {
                    const {[id]: _dropped, ...rest} = state.projects;
                    return {projects: rest};
                });
            },

            entry(id: string): ProjectEntry {
                return store.projects()[id] ?? EMPTY;
            },

            /** Opens a project: fetches the first time, and does nothing when there is already data or a fetch. */
            async open(id: string): Promise<void> {
                const entry = store.projects()[id];
                // A failed first load waits for the user's retry rather than fetching again by itself
                if (entry?.data && entry.data.version < CHART_DATA_VERSION) {
                    // Older data has other field names, so it would plot as NaN: drop it and fetch afresh
                    return firstLoad(id);
                }
                if (entry && (entry.data || entry.loading || entry.loadError || entry.noAccess)) {
                    return;
                }
                await firstLoad(id);
            },

            /** Tries the first load again after it failed. */
            async retry(id: string): Promise<void> {
                await firstLoad(id);
            },

            /** A full pull. The old data stays until the new data replaces it in one step. */
            async refresh(id: string): Promise<void> {
                const entry = store.projects()[id];
                if (!entry?.data) {
                    return firstLoad(id);
                }
                if (entry.refreshing) {
                    return;
                }
                update(id, {refreshing: true, refreshError: null});
                try {
                    const data = await firstValueFrom(api.chartData(id));
                    update(id, {data, refreshing: false});
                } catch (error) {
                    if (isForbidden(error)) {
                        dropForbidden(id);
                    } else {
                        update(id, {refreshing: false, refreshError: problemMessage(error, 'The refresh failed.')});
                    }
                }
            },

        };

    }),
);

import {computed, inject} from '@angular/core';
import {patchState, signalStore, withComputed, withMethods, withState} from '@ngrx/signals';
import {AmyProjectApi, AmyProjectSummary} from '@app/services/amy-project-api';
import {firstValueFrom} from 'rxjs';


interface ProjectSelectionState {
    /** The Amy projects the signed-in user can reach, as the server lists them. */
    projects: AmyProjectSummary[];
    /** The Selected project: set by choosing it in the Project selector or by opening any page of a project. Never persisted. */
    selectedId: string | null;
}


/**
 * The project list and the Selected project, app-wide: the single source of truth for the Project selector and for what
 * depends on the Selected project (such as the "Project settings" menu item).
 */
export const ProjectSelectionStore = signalStore(
    {providedIn: 'root'},
    withState<ProjectSelectionState>({projects: [], selectedId: null}),
    withComputed(store => ({

        sortedProjects: computed(() => [...store.projects()].sort((a, b) => a.name.localeCompare(b.name))),

        selectedProject: computed(() => store.projects().find(p => p.id === store.selectedId()) ?? null),

    })),
    withMethods((store, api = inject(AmyProjectApi)) => {

        // Only the latest load may apply its result: a slower, older response must not overwrite a newer one
        let latestLoad = 0;

        const load = async (): Promise<void> => {
            const thisLoad = ++latestLoad;
            try {
                const projects = await firstValueFrom(api.myProjects());
                if (thisLoad !== latestLoad) {
                    return;
                }
                // A Selected project the user can no longer reach is forgotten
                const stillReachable = projects.some(p => p.id === store.selectedId());
                patchState(store, {projects, ...(stillReachable ? {} : {selectedId: null})});
            } catch {
                if (thisLoad === latestLoad) {
                    patchState(store, {projects: [], selectedId: null});
                }
            }
        };

        return {

            /** Fetches the user's projects. A failure leaves the list empty and nothing selected. */
            load,

            /** Makes a project the Selected project. A project the list does not know yet (just created) triggers a reload. */
            async select(id: string): Promise<void> {
                patchState(store, {selectedId: id});
                if (!store.projects().some(p => p.id === id)) {
                    await load();
                }
            },

            /** Forgets everything, when the user signs out. */
            reset(): void {
                latestLoad++; // a load still in flight must not repopulate after sign-out
                patchState(store, {projects: [], selectedId: null});
            },

        };

    }),
);

import {inject, Injectable, signal} from '@angular/core';
import {AmyProjectApi, ProjectMarker} from '@app/services/amy-project-api';


/**
 * The date markers a project admin defined for the project the dashboard shows. Provided by the dashboard page, which loads
 * them whenever it shows a project (so a visit to the settings page and back picks up changes); the cards offer them in
 * their options menus. A failure to load leaves none, as markers only decorate the charts.
 */
@Injectable()
export class ProjectMarkersStore {


    private readonly api = inject(AmyProjectApi);


    private readonly _markers = signal<ProjectMarker[]>([]);


    /** The project's markers, earliest first. */
    readonly markers = this._markers.asReadonly();


    load(projectId: string): void {

        this._markers.set([]);
        this.api.projectMarkers(projectId).subscribe({
            next: result => this._markers.set(withStableIds(result.markers)),
            error: () => this._markers.set([]),
        });

    }


}


/**
 * The [markers] with each id replaced by its date and label. The stored ids change whenever the settings are saved, but a
 * viewer's choice of markers, remembered by the browser, must outlast that; a repeat of a date and label is dropped.
 */
function withStableIds(markers: ProjectMarker[]): ProjectMarker[] {

    const byKey = new Map<string, ProjectMarker>();
    for (const marker of markers) {
        const id = `${marker.date}|${marker.label}`;
        if (!byKey.has(id)) {
            byKey.set(id, {...marker, id});
        }
    }
    return [...byKey.values()];

}

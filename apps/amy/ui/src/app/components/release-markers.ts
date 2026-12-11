import {DateTime} from 'luxon';
import {ChartRelease, ProjectMarker} from '@app/services/amy-project-api';


/** A release to mark on a chart: where it falls on the chart's date axis, and what to call it. */
export interface ReleaseMarker<V extends number | string = number | string> {
    name: string;
    /** The release date, a yyyy-MM-dd calendar date. */
    date: string;
    released: boolean;
    /** A Jira release, or a marker the project defined. */
    kind: 'release' | 'marker';
    /** The position on the x axis: the value of a number axis, or the label of the category a category axis puts the date in. */
    value: V;
}


/**
 * The [releases] to mark on a chart: none unless [show], else those whose date [position] places on the chart's axis
 * ([position] answers null for a date the axis does not cover). [releases] is undefined in chart data from a backend that
 * predates releases, or held in the browser from before; that has none to mark.
 */
export function releaseMarkers<V extends number | string>(
    releases: readonly ChartRelease[] | undefined, show: boolean, position: (date: DateTime) => V | null
): ReleaseMarker<V>[] {

    if (!show || !releases) {
        return [];
    }
    return releases.flatMap(release => {
        const value = position(DateTime.fromISO(release.releaseDate));
        return value === null ? [] : [{name: release.name, date: release.releaseDate, released: release.released, kind: 'release' as const, value}];
    });

}


/** The [markers] the viewer chose (by id) as markers on the chart, placed like releases: those [position] answers null for are left out. */
export function customMarkers<V extends number | string>(
    markers: readonly ProjectMarker[], chosen: ReadonlySet<string>, position: (date: DateTime) => V | null
): ReleaseMarker<V>[] {

    return markers.filter(marker => chosen.has(marker.id)).flatMap(marker => {
        const value = position(DateTime.fromISO(marker.date));
        return value === null ? [] : [{name: marker.label, date: marker.date, released: true, kind: 'marker' as const, value}];
    });

}


/** The vertical lines of the [markers], for an x axis' `crossLines`: solid for a release made, dashed for one still to come. */
export function releaseCrossLines<V extends number | string>(markers: readonly ReleaseMarker<V>[]) {

    return markers.map(marker => ({
        type: 'line' as const,
        value: marker.value,
        // Releases are plum, solid once made and dashed before; a project's own markers are teal and dotted
        stroke: marker.kind === 'marker' ? '#2a9d8f' : '#6d597a',
        strokeWidth: 1.5,
        lineDash: marker.kind === 'marker' ? [2, 4] : marker.released ? [] : [6, 4],
        label: {text: marker.name, position: 'top' as const, fontSize: 11},
    }));

}

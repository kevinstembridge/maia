import {Injector, runInInjectionContext} from '@angular/core';
import {AmyProjectApi, ChartData} from '@app/services/amy-project-api';
import {of} from 'rxjs';
import {CHART_DATA_VERSION, ProjectDataStore} from './project-data-store';


function chartData(version: number): ChartData {
    return {
        version, projectId: 'p1', projectName: 'P', fetchedAt: '2026-01-01T00:00:00Z', columns: [], triageColumn: 'Triage',
        backlogColumns: [], missingBacklogColumns: [], doneColumn: 'Done', waitingColumns: [], issues: [], unmappedIssueCount: 0, excludedByBoardCount: 0, releases: [],
    };
}


describe('ProjectDataStore open', () => {

    function setup(...responses: ChartData[]) {
        const chartDataCalls: string[] = [];
        const api = {chartData: (id: string) => { chartDataCalls.push(id); return of(responses[chartDataCalls.length - 1]); }};
        const injector = Injector.create({providers: [{provide: AmyProjectApi, useValue: api}]});
        return {store: runInInjectionContext(injector, () => new ProjectDataStore()), chartDataCalls};
    }

    it('reuses held data of the current version without fetching', async () => {
        const {store, chartDataCalls} = setup(chartData(CHART_DATA_VERSION));
        await store.open('p1');

        await store.open('p1');

        expect(chartDataCalls).toEqual(['p1']);
    });

    it('discards held data from an older version and fetches again', async () => {
        const fresh = chartData(CHART_DATA_VERSION);
        const {store, chartDataCalls} = setup(chartData(CHART_DATA_VERSION - 1), fresh);
        await store.open('p1');

        await store.open('p1');

        expect(chartDataCalls).toEqual(['p1', 'p1']);
        expect(store.entry('p1').data).toBe(fresh);
    });

    it('discards held version 5 data, which has no column visits', async () => {
        const {store, chartDataCalls} = setup(chartData(5), chartData(CHART_DATA_VERSION));
        await store.open('p1');

        await store.open('p1');

        expect(chartDataCalls).toEqual(['p1', 'p1']);
        expect(CHART_DATA_VERSION).toBe(6);
    });

});

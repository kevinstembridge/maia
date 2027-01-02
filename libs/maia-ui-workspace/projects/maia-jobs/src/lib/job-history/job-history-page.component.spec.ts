import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {provideZonelessChangeDetection} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideLuxonDateAdapter} from '@angular/material-luxon-adapter';
import {MatDialog} from '@angular/material/dialog';
import {provideRouter} from '@angular/router';
import {of} from 'rxjs';
import {JobExecutionStatus} from '@app/gen-components/org/maiaframework/job/JobExecutionStatus';
import {JobsApiService} from '../jobs-dashboard/services/jobs-api.service';
import {JobHistoryPageComponent} from './job-history-page.component';

describe('abandoning a job in the job history', () => {

    const runningItem = {
        jobExecutionId: 'exec-1',
        jobName: 'some-job',
        invokedBy: 'someone',
        startTimestamp: '2026-01-01T00:00:00Z',
        status: JobExecutionStatus.RUNNING,
        metrics: {},
    };

    const jobsService = {
        searchJobExecutionHistory: vi.fn(() => of({results: [runningItem], totalResultCount: 1, offset: 0, limit: 20})),
        getJobsState: vi.fn(() => of([])),
        abandonJobExecution: vi.fn(() => of(undefined)),
    };

    let fixture: ComponentFixture<JobHistoryPageComponent>;

    beforeEach(async () => {
        vi.clearAllMocks();
        TestBed.configureTestingModule({
            imports: [JobHistoryPageComponent],
            providers: [provideZonelessChangeDetection(), provideRouter([]), provideLuxonDateAdapter()],
        });
        TestBed.overrideProvider(JobsApiService, {useValue: jobsService});
        fixture = TestBed.createComponent(JobHistoryPageComponent);
        fixture.componentRef.setInput('canAbandon', true);
        await fixture.whenStable();
        button(fixture.nativeElement, 'Abandon').click();
        await fixture.whenStable();
    });

    afterEach(() => TestBed.inject(MatDialog).closeAll());

    function button(parent: ParentNode, label: string): HTMLButtonElement {
        return Array.from(parent.querySelectorAll('button')).find(b => b.textContent?.trim() === label)!;
    }

    function dialog(): HTMLElement {
        return document.querySelector<HTMLElement>('.maia-abandon-job-dialog')!;
    }

    async function closeWith(label: string) {
        const closed = new Promise<void>(resolve =>
            TestBed.inject(MatDialog).openDialogs[0].afterClosed().subscribe(() => resolve()));
        button(dialog(), label).click();
        await closed;
    }

    it('asks for confirmation first, naming the job', () => {
        expect(dialog().textContent).toContain('some-job');
        expect(jobsService.abandonJobExecution).not.toHaveBeenCalled();
    });

    it('abandons the job once confirmed', async () => {
        await closeWith('Abandon');
        expect(jobsService.abandonJobExecution).toHaveBeenCalledExactlyOnceWith('exec-1');
    });

    it('does nothing if cancelled', async () => {
        await closeWith('Cancel');
        expect(jobsService.abandonJobExecution).not.toHaveBeenCalled();
    });

});

import {beforeEach, describe, expect, it, vi} from 'vitest';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {provideZonelessChangeDetection} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {MatDialog} from '@angular/material/dialog';
import {provideRouter} from '@angular/router';
import {of} from 'rxjs';
import {PropsDashboardPage} from './props-dashboard-page';

describe('changing an override in the props dashboard', () => {

    const property = {
        propertyName: 'app.timeout', effectiveValue: '10s', environmentValue: '5s', sourceName: 'database',
        isOverridden: true, isRedundant: false, isSensitive: false,
    };

    const serverError = {status: 500, statusText: 'Server Error'};

    let fixture: ComponentFixture<PropsDashboardPage>;
    let http: HttpTestingController;
    let dialogResult: unknown;

    beforeEach(async () => {
        vi.spyOn(console, 'error').mockImplementation(() => {});
        TestBed.configureTestingModule({
            imports: [PropsDashboardPage],
            providers: [
                provideZonelessChangeDetection(), provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
                {provide: MatDialog, useValue: {open: () => ({afterClosed: () => of(dialogResult)})}},
            ],
        });
        fixture = TestBed.createComponent(PropsDashboardPage);
        http = TestBed.inject(HttpTestingController);
        fixture.detectChanges();
        http.expectOne('/api/ops/props').flush([property]);
        await fixture.whenStable();
    });

    function page(): HTMLElement {
        return fixture.nativeElement;
    }

    function message(): string | undefined {
        return page().querySelector('[role=alert] span')?.textContent?.trim();
    }

    async function save() {
        dialogResult = {propertyName: 'app.timeout', propertyValue: '20s', comment: null, reviewDate: null};
        page().querySelector<HTMLButtonElement>('[aria-label="Edit app.timeout"]')!.click();
        await fixture.whenStable();
        return http.expectOne({method: 'POST', url: '/api/ops/props/app.timeout'});
    }

    it('says when it could not be saved, until the next attempt', async () => {
        (await save()).flush(null, serverError);
        await fixture.whenStable();
        expect(message()).toBe('The override of app.timeout could not be saved.');
        expect(page().querySelector('.maia-prop-value')?.textContent).toBe('10s');

        (await save()).flush({...property, effectiveValue: '20s'});
        await fixture.whenStable();
        expect(message()).toBeUndefined();
        expect(page().querySelector('.maia-prop-value')?.textContent).toBe('20s');
    });

    it('says when it could not be removed, until dismissed', async () => {
        dialogResult = {comment: null};
        page().querySelector<HTMLButtonElement>('[aria-label="Remove app.timeout"]')!.click();
        await fixture.whenStable();
        http.expectOne({method: 'DELETE', url: '/api/ops/props/app.timeout'}).flush(null, serverError);
        await fixture.whenStable();
        expect(message()).toBe('The override of app.timeout could not be removed.');

        page().querySelector<HTMLButtonElement>('[role=alert] button')!.click();
        await fixture.whenStable();
        expect(message()).toBeUndefined();
    });

});

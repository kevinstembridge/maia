import {beforeEach, describe, expect, it, vi} from 'vitest';
import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {provideZonelessChangeDetection} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {ElasticIndicesPage} from './elastic-indices-page';

describe('loading the elastic indices', () => {

    let fixture: ComponentFixture<ElasticIndicesPage>;

    beforeEach(() => {
        TestBed.configureTestingModule({
            imports: [ElasticIndicesPage],
            providers: [
                provideZonelessChangeDetection(), provideRouter([]), provideHttpClient(), provideHttpClientTesting()
            ],
        });
        fixture = TestBed.createComponent(ElasticIndicesPage);
    });

    // The page waits a moment before it sends a request.
    async function nextRequest() {
        const http = TestBed.inject(HttpTestingController);
        await fixture.whenStable();
        return vi.waitFor(() => http.expectOne('/api/ops/elastic_indices_state'));
    }

    function text(selector: string): string | undefined {
        return (fixture.nativeElement as HTMLElement).querySelector(selector)?.textContent?.trim();
    }

    it('says that they could not be loaded, and can try again', async () => {
        vi.spyOn(console, 'error').mockImplementation(() => {});

        (await nextRequest()).flush(null, {status: 500, statusText: 'Server Error'});
        await fixture.whenStable();

        expect(text('[role=alert] span')).toBe('Failed to load indices.');
        expect(text('.maia-elastic-indices-empty')).toBeUndefined();

        (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('[role=alert] button')!.click();
        (await nextRequest()).flush([]);
        await fixture.whenStable();

        expect(text('[role=alert]')).toBeUndefined();
    });

    it('says that none match the filter when there are none', async () => {
        (await nextRequest()).flush([]);
        await fixture.whenStable();

        expect(text('.maia-elastic-indices-empty')).toBe('No indices match your filter.');
        expect(text('[role=alert]')).toBeUndefined();
    });

});

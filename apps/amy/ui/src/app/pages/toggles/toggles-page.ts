import {ChangeDetectionStrategy, Component} from '@angular/core';
import {PageLayout} from '@maia/maia-ui';
import {TogglesDashboardPage} from '@maia/maia-toggles';

/** Maia's feature toggles dashboard inside amy's signed-in area. The route needs MAIA_TOGGLES_READ. */
@Component({
    imports: [PageLayout, TogglesDashboardPage],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
        <maia-page-layout pageTitle="Feature toggles" dataPageId="toggles">
            <maia-toggles-dashboard-page />
        </maia-page-layout>
    `
})
export class TogglesPage {}

import {ChangeDetectionStrategy, Component} from '@angular/core';
import {PageLayout} from '@maia/maia-ui';
import {PropsDashboardPage} from '@maia/maia-props';

/** Maia's properties dashboard inside amy's signed-in area. The route needs MAIA_PROPS_READ. */
@Component({
    imports: [PageLayout, PropsDashboardPage],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
        <maia-page-layout pageTitle="Properties" dataPageId="properties">
            <maia-props-dashboard-page />
        </maia-page-layout>
    `
})
export class PropertiesPage {}

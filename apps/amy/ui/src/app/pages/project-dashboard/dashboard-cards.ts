import {Type} from '@angular/core';
import {AgeingChartCard} from '@app/components/ageing-chart-card/ageing-chart-card';
import {CorrectnessChartCard} from '@app/components/correctness-chart-card/correctness-chart-card';
import {ThroughputChartCard} from '@app/components/throughput-chart-card/throughput-chart-card';
import {ForecastChartCard} from '@app/components/forecast-chart-card/forecast-chart-card';
import {CycleTimeChartCard} from '@app/components/cycle-time-chart-card/cycle-time-chart-card';
import {FlowEfficiencyChartCard} from '@app/components/flow-efficiency-chart-card/flow-efficiency-chart-card';
import {LeadTimeChartCard} from '@app/components/lead-time-chart-card/lead-time-chart-card';


/** A chart card on the project dashboard. Every card component takes the project's chart data as its `data` input. */
export interface DashboardCardDefinition {
    id: string;
    component: Type<unknown>;
}


/**
 * The dashboard's cards, in display order. Adding a chart means writing its component and adding one entry here; the
 * dashboard page itself does not change.
 */
export const DASHBOARD_CARDS: readonly DashboardCardDefinition[] = [
    {id: 'ageing', component: AgeingChartCard},
    {id: 'correctness', component: CorrectnessChartCard},
    {id: 'cycle-time', component: CycleTimeChartCard},
    {id: 'lead-time', component: LeadTimeChartCard},
    {id: 'flow-efficiency', component: FlowEfficiencyChartCard},
    {id: 'throughput', component: ThroughputChartCard},
    {id: 'forecast', component: ForecastChartCard},
];

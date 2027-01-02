import {Component, computed, input, output, ChangeDetectionStrategy} from '@angular/core';
import {DatePipe} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {JobExecutionHistoryItemResponseDto} from '@app/gen-components/org/maiaframework/job/JobExecutionHistoryItemResponseDto';
import {deriveHistoryStatus, formatDuration, HistoryStatus} from '../../state/job-history-filtering';

const STATUS_LABELS: Record<HistoryStatus, string> = {
    running: 'Running',
    success: 'Success',
    failed: 'Failed',
    abandoned: 'Abandoned',
};

@Component({
    selector: 'maia-job-execution-history-card',
    host: {class: 'maia-job-execution'},
    templateUrl: './job-execution-history-card.component.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    imports: [MatButtonModule, DatePipe]
})
export class JobExecutionHistoryCardComponent {


    historyItem = input.required<JobExecutionHistoryItemResponseDto>();


    canAbandon = input<boolean>(false);


    displayStackTrace = output<string>();

    displayJobMetrics = output<any>();

    abandonExecution = output<string>();


    status = computed<HistoryStatus>(() => deriveHistoryStatus(this.historyItem()));

    statusLabel = computed<string>(() => STATUS_LABELS[this.status()]);

    durationLabel = computed<string>(() =>
        formatDuration(this.historyItem().startTimestamp, this.historyItem().endTimestamp)
    );


    onDisplayStackTrace() {
        this.displayStackTrace.emit(this.historyItem().jobExecutionId);
    }


    onAbandonExecution() {
        this.abandonExecution.emit(this.historyItem().jobExecutionId);
    }


    onDisplayJobMetrics() {
        this.displayJobMetrics.emit(this.historyItem().metrics);
    }


}

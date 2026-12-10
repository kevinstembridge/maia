import {ChangeDetectionStrategy, Component, inject, input} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {
    MAT_DIALOG_DATA, MatDialog, MatDialogActions, MatDialogClose, MatDialogContent, MatDialogTitle
} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';


/** What a chart's help dialog says: why the chart exists, and how what it shows is worked out. */
export interface ChartHelpContent {
    /** The chart's name, which titles the dialog. */
    title: string;
    /** What the chart is for, and how to read it. */
    purpose: string;
    /** How the figures are calculated, one statement per entry. */
    calculation: string[];
}


/** The dialog of a chart's help button. */
@Component({
    selector: 'app-chart-help-dialog',
    imports: [MatButtonModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatDialogClose],
    template: `
        <div data-testid="chart-help-dialog">
            <h2 mat-dialog-title data-testid="chart-help-title">{{ help.title }}</h2>
            <mat-dialog-content class="content">
                <h3>Purpose</h3>
                <p data-testid="chart-help-purpose">{{ help.purpose }}</p>
                <h3>How it is calculated</h3>
                <ul data-testid="chart-help-calculation">
                    @for (line of help.calculation; track line) {
                        <li>{{ line }}</li>
                    }
                </ul>
            </mat-dialog-content>
            <mat-dialog-actions>
                <button mat-flat-button type="button" mat-dialog-close data-testid="chart-help-close">Close</button>
            </mat-dialog-actions>
        </div>
    `,
    styles: `
        .content { max-width: 36rem; }
        h3 { margin: 1rem 0 0.25rem; font-size: 1rem; }
        p, ul { margin: 0; }
        ul { padding-left: 1.25rem; }
        li + li { margin-top: 0.375rem; }
    `,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChartHelpDialog {

    protected readonly help = inject<ChartHelpContent>(MAT_DIALOG_DATA);

}


/** The help icon at the top right of a chart card; it opens a dialog explaining the chart. Its test id is `<testIdPrefix>-help`. */
@Component({
    selector: 'app-chart-help',
    imports: [MatButtonModule, MatIconModule],
    template: `
        <button mat-icon-button type="button" (click)="open()" [attr.aria-label]="'About the ' + content().title + ' chart'"
                title="About this chart" [attr.data-testid]="testIdPrefix() + '-help'">
            <mat-icon>help_outline</mat-icon>
        </button>
    `,
    styles: ':host {display: contents}',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChartHelp {

    readonly content = input.required<ChartHelpContent>();

    readonly testIdPrefix = input.required<string>();

    private readonly dialog = inject(MatDialog);

    protected open(): void {
        this.dialog.open(ChartHelpDialog, {data: this.content()});
    }

}

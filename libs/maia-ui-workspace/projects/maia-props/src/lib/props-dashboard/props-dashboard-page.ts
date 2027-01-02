import {Component, effect, inject, OnInit, ChangeDetectionStrategy} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {PropsApiService} from './services/props-api.service';
import {PropsDashboardStore} from './state/props-dashboard-store';
import {buildPropsQueryParams, parsePropsFiltersFromParams} from './state/props-dashboard-filtering';
import {PropertyResponseDto} from '@app/gen-components/org/maiaframework/props/PropertyResponseDto';
import {EditPropertyDialog, EditPropertyDialogData, EditPropertyDialogResult} from './dialogs/edit-property-dialog/edit-property-dialog';
import {RemoveOverrideDialog, RemoveOverrideDialogData, RemoveOverrideDialogResult} from './dialogs/remove-override-dialog/remove-override-dialog';
import {PropertyHistoryDialog, PropertyHistoryDialogData} from './dialogs/property-history-dialog/property-history-dialog';
import {PropsCard} from './components/props-card/props-card';


@Component({
    selector: 'maia-props-dashboard-page',
    host: {class: 'maia-props-dashboard'},
    templateUrl: './props-dashboard-page.html',
    imports: [MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule, MatProgressSpinnerModule, PropsCard],
    changeDetection: ChangeDetectionStrategy.Eager,
    providers: [PropsApiService, PropsDashboardStore]
})
export class PropsDashboardPage implements OnInit {


    readonly store = inject(PropsDashboardStore);

    private route = inject(ActivatedRoute);
    private router = inject(Router);


    constructor(
        private propsService: PropsApiService,
        private dialog: MatDialog
    ) {

        const initialFilters = parsePropsFiltersFromParams(this.route.snapshot.queryParamMap);
        this.store.onNameFilterChanged(initialFilters.nameFilter);
        this.store.onOverriddenOnlyToggled(initialFilters.overriddenOnly);
        this.store.onRedundantOnlyToggled(initialFilters.redundantOnly);
        this.store.onOverdueOnlyToggled(initialFilters.overdueOnly);

        effect(() => {
            this.router.navigate([], {
                relativeTo: this.route,
                queryParams: buildPropsQueryParams({
                    nameFilter: this.store.nameFilter(),
                    overriddenOnly: this.store.overriddenOnly(),
                    redundantOnly: this.store.redundantOnly(),
                    overdueOnly: this.store.overdueOnly(),
                }),
                replaceUrl: true,
            });
        });

    }


    ngOnInit() {
        this.store.fetchAllProperties();
    }


    onNameFilterInput(event: Event) {
        this.store.onNameFilterChanged((event.target as HTMLInputElement).value);
    }


    onNameFilterCleared() {
        this.store.onNameFilterChanged('');
    }


    onOverriddenOnlyToggled(): void {
        this.store.onOverriddenOnlyToggled(!this.store.overriddenOnly());
    }


    onRedundantOnlyToggled(): void {
        this.store.onRedundantOnlyToggled(!this.store.redundantOnly());
    }


    onOverdueOnlyToggled(): void {
        this.store.onOverdueOnlyToggled(!this.store.overdueOnly());
    }


    onAddOverride() {

        this.openEditDialog({propertyName: null, currentValue: null, currentReviewDate: null, isSensitive: false});

    }


    onEdit(row: PropertyResponseDto) {

        this.openEditDialog({
            propertyName: row.propertyName,
            currentValue: row.isSensitive ? null : (row.effectiveValue ?? null),
            currentReviewDate: row.reviewDate ?? null,
            isSensitive: row.isSensitive,
        });

    }


    private openEditDialog(data: EditPropertyDialogData) {

        const dialogRef = this.dialog.open(EditPropertyDialog, {width: '600px', data});

        dialogRef.afterClosed().subscribe((result: EditPropertyDialogResult | undefined) => {
            if (result) {
                this.store.dismissActionError();
                this.propsService.setProperty(result.propertyName, result.propertyValue, result.comment, result.reviewDate).subscribe({
                    next: updated => this.store.applyPropertyUpdate(updated),
                    error: err => this.onActionFailed(`The override of ${result.propertyName} could not be saved.`, err),
                });
            }
        });

    }


    onRemove(row: PropertyResponseDto) {

        const data: RemoveOverrideDialogData = {propertyName: row.propertyName};
        const dialogRef = this.dialog.open(RemoveOverrideDialog, {width: '480px', data});

        dialogRef.afterClosed().subscribe((result: RemoveOverrideDialogResult | undefined) => {
            if (result) {
                // Deliberately refetches rather than using store.applyPropertyRemoval(): removing an
                // override doesn't necessarily remove the row — if the property also has a real
                // Environment value (the common case), the row must revert to showing that value,
                // not disappear. Only a refetch can know which outcome applies.
                this.store.dismissActionError();
                this.propsService.removeProperty(row.propertyName, result.comment).subscribe({
                    next: () => this.store.retryFetch(),
                    error: err => this.onActionFailed(`The override of ${row.propertyName} could not be removed.`, err),
                });
            }
        });

    }


    private onActionFailed(message: string, err: unknown) {

        console.error(err);
        this.store.onActionFailed(message);

    }


    onHistory(row: PropertyResponseDto) {

        this.propsService.getPropertyHistory(row.propertyName).subscribe(historyItems => {
            const data: PropertyHistoryDialogData = {propertyName: row.propertyName, historyItems};
            this.dialog.open(PropertyHistoryDialog, {width: '900px', maxWidth: '95vw', data});
        });

    }


}

import {ChangeDetectionStrategy, Component, inject, input, OnInit, signal} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {MatInputModule} from '@angular/material/input';
import {AmyProjectApi, problemMessage} from '@app/services/amy-project-api';


/** One row being edited: a date as yyyy-MM-dd (empty until chosen) and a label. */
interface MarkerRow {
    date: string;
    label: string;
}


/**
 * The project's date markers: dates with labels that the charts can mark, such as a planning milestone. The list is edited
 * as a whole and saved with one button, which replaces what is stored.
 */
@Component({
    selector: 'app-project-markers-section',
    imports: [MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule],
    templateUrl: './project-markers-section.html',
    styleUrl: './project-markers-section.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectMarkersSection implements OnInit {


    readonly projectId = input.required<string>();


    private readonly api = inject(AmyProjectApi);


    protected readonly rows = signal<MarkerRow[]>([]);


    protected readonly saving = signal(false);


    protected readonly saved = signal(false);


    protected readonly error = signal<string | null>(null);


    ngOnInit(): void {

        this.api.projectMarkers(this.projectId()).subscribe({
            next: result => this.rows.set(result.markers.map(m => ({date: m.date, label: m.label}))),
            error: err => this.error.set(problemMessage(err, 'The markers could not be loaded.')),
        });

    }


    protected add(): void {
        this.saved.set(false);
        this.rows.update(rows => [...rows, {date: '', label: ''}]);
    }


    protected remove(index: number): void {
        this.saved.set(false);
        this.rows.update(rows => rows.filter((_, i) => i !== index));
    }


    protected edit(index: number, change: Partial<MarkerRow>): void {
        this.saved.set(false);
        this.rows.update(rows => rows.map((row, i) => i === index ? {...row, ...change} : row));
    }


    /** Every row needs a date and a label. */
    protected canSave(): boolean {
        return !this.saving() && this.rows().every(row => row.date !== '' && row.label.trim() !== '');
    }


    protected save(): void {

        this.saving.set(true);
        this.saved.set(false);
        this.error.set(null);

        this.api.saveProjectMarkers(this.projectId(), this.rows().map(row => ({date: row.date, label: row.label.trim()}))).subscribe({
            next: result => {
                this.rows.set(result.markers.map(m => ({date: m.date, label: m.label})));
                this.saving.set(false);
                this.saved.set(true);
            },
            error: err => {
                this.saving.set(false);
                this.error.set(problemMessage(err, 'The markers could not be saved.'));
            },
        });

    }


}

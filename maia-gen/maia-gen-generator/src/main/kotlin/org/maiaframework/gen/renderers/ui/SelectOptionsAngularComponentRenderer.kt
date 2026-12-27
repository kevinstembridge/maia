package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.SelectOptionsDef

/**
 * Renders a standalone Angular component that offers every record of a Selectable Entity in a Material select. It is a
 * form control (`formControlName`, `[formControl]`, `[formField]`) that shows display names and whose value is the id of
 * the picked record, or null once cleared. It shows the control's validation errors, a failure to load the list, and
 * that the current value is not in the list. Such a value is kept, and so submitted, until the user picks another.
 */
class SelectOptionsAngularComponentRenderer(private val selectOptionsDef: SelectOptionsDef) : AbstractTypescriptRenderer() {


    private val refDtoName = selectOptionsDef.entityRefDef.dtoUqcn


    init {

        addImport("@angular/core", "ChangeDetectionStrategy")
        addImport("@angular/core", "Component")
        addImport("@angular/core", "booleanAttribute")
        addImport("@angular/core", "inject")
        addImport("@angular/core", "input")
        addImport("@angular/core", "signal")
        addImport("@angular/core/rxjs-interop", "takeUntilDestroyed")
        addImport("@angular/forms", "ControlValueAccessor")
        addImport("@angular/forms", "FormControl")
        addImport("@angular/forms", "FormGroupDirective")
        addImport("@angular/forms", "NgControl")
        addImport("@angular/forms", "ReactiveFormsModule")
        addImport("@angular/forms", "TouchedChangeEvent")
        addImport("@angular/material/core", "ErrorStateMatcher")
        addImport("@angular/material/form-field", "MatFormFieldModule")
        addImport("@angular/material/select", "MatOption")
        addImport("@angular/material/select", "MatSelect")
        addImport(selectOptionsDef.angularServiceTypescriptImport)
        addImport(selectOptionsDef.entityRefDef.refDtoTypescriptImport)

    }


    override fun renderedFilePath(): String {

        return selectOptionsDef.angularComponentRenderedFilePath

    }


    override fun renderSourceBody() {

        append($$"""
            |
            |
            |@Component({
            |    // The errors shown belong to the control this component is bound to, and a reactive one changes without notice.
            |    changeDetection: ChangeDetectionStrategy.Eager,
            |    imports: [
            |        MatFormFieldModule,
            |        MatOption,
            |        MatSelect,
            |        ReactiveFormsModule,
            |    ],
            |    selector: '$${selectOptionsDef.angularComponentSelector}',
            |    // Lay out as if the form field were a direct child of the host's parent.
            |    styles: [':host { display: contents; }'],
            |    template: `
            |        <mat-form-field appearance="outline">
            |            <mat-label>{{ label() }}</mat-label>
            |            <mat-select
            |                [placeholder]="placeholder()"
            |                [formControl]="selectControl"
            |                [errorStateMatcher]="errorStateMatcher"
            |            >
            |                @if (clearable()) {
            |                    <mat-option [value]="null">None</mat-option>
            |                }
            |                @if (isLoading()) {
            |                    <mat-option disabled>Loading...</mat-option>
            |                }
            |                @for (option of options(); track option.id) {
            |                    <mat-option [value]="option.id">{{ option.displayName }}</mat-option>
            |                }
            |            </mat-select>
            |            @for (message of errorMessages(); track message) {
            |                <mat-error>{{ message }}</mat-error>
            |            }
            |        </mat-form-field>
            |    `
            |})
            |export class $${selectOptionsDef.angularComponentClassName} implements ControlValueAccessor {
            |
            |
            |    readonly label = input('');
            |
            |
            |    readonly placeholder = input('');
            |
            |
            |    /** Offers a choice that sets the value to null. */
            |    readonly clearable = input(false, { transform: booleanAttribute });
            |
            |
            |    protected readonly selectControl = new FormControl<string | null>(null);
            |
            |
            |    protected readonly options = signal<$$refDtoName[]>([]);
            |
            |
            |    protected readonly isLoading = signal(true);
            |
            |
            |    protected readonly loadFailed = signal(false);
            |
            |
            |    private readonly ngControl = inject(NgControl, { optional: true, self: true });
            |
            |
            |    private readonly parentForm = inject(FormGroupDirective, { optional: true });
            |
            |
            |    private onChange: (value: string | null) => void = () => {};
            |
            |
            |    private onTouched: () => void = () => {};
            |
            |
            |    /** Shows the error state of the control this component is bound to, not that of the inner select control. */
            |    protected readonly errorStateMatcher: ErrorStateMatcher = {
            |        isErrorState: () => this.loadFailed() || this.isChoiceMissing() || this.showsValidationErrors()
            |    };
            |
            |
            |    constructor() {
            |
            |        if (this.ngControl) {
            |            this.ngControl.valueAccessor = this;
            |        }
            |
            |        this.selectControl.valueChanges.pipe(takeUntilDestroyed()).subscribe(value => this.onChange(value));
            |
            |        this.selectControl.events.pipe(takeUntilDestroyed()).subscribe(event => {
            |            if (event instanceof TouchedChangeEvent && event.touched) {
            |                this.onTouched();
            |            }
            |        });
            |
            |        inject($${selectOptionsDef.angularServiceClassName}).fetchAll().pipe(takeUntilDestroyed()).subscribe({
            |            next: options => {
            |                this.options.set(options);
            |                this.isLoading.set(false);
            |            },
            |            error: err => {
            |                console.error(err);
            |                this.loadFailed.set(true);
            |                this.isLoading.set(false);
            |            }
            |        });
            |
            |    }
            |
            |
            |    writeValue(value: string | null): void {
            |
            |        this.selectControl.reset(value ?? null, { emitEvent: false });
            |
            |    }
            |
            |
            |    registerOnChange(fn: (value: string | null) => void): void {
            |
            |        this.onChange = fn;
            |
            |    }
            |
            |
            |    registerOnTouched(fn: () => void): void {
            |
            |        this.onTouched = fn;
            |
            |    }
            |
            |
            |    setDisabledState(isDisabled: boolean): void {
            |
            |        if (isDisabled) {
            |            this.selectControl.disable({ emitEvent: false });
            |        } else {
            |            this.selectControl.enable({ emitEvent: false });
            |        }
            |
            |    }
            |
            |
            |    protected errorMessages(): string[] {
            |
            |        const listMessages = this.listMessages();
            |
            |        if (!this.showsValidationErrors()) {
            |            return listMessages;
            |        }
            |
            |        const validationMessages = Object.entries(this.ngControl?.errors ?? {})
            |            .map(([kind, error]) => this.messageFor(kind, error))
            |            .filter(message => message !== null);
            |
            |        return [...listMessages, ...validationMessages];
            |
            |    }
            |
            |
            |    private listMessages(): string[] {
            |
            |        if (this.loadFailed()) {
            |            return [`The choices for ${this.label()} could not be loaded.`];
            |        }
            |
            |        return this.isChoiceMissing() ? [`The current choice for ${this.label()} is no longer in the list.`] : [];
            |
            |    }
            |
            |
            |    /** The select looks empty then, although the control still holds the id. */
            |    private isChoiceMissing(): boolean {
            |
            |        const id = this.selectControl.value;
            |        return !!id && !this.isLoading() && !this.loadFailed() && !this.options().some(option => option.id === id);
            |
            |    }
            |
            |
            |    private showsValidationErrors(): boolean {
            |
            |        const control = this.ngControl?.control;
            |        return !!control && control.invalid && (control.touched || !!this.parentForm?.submitted);
            |
            |    }
            |
            |
            |    /** An error of a signal form carries its message. A reactive one is a flag, or a message under the key `message`. */
            |    private messageFor(kind: string, error: any): string | null {
            |
            |        if (typeof error?.message === 'string') {
            |            return error.message;
            |        }
            |
            |        if (kind === 'required') {
            |            return `${this.label()} is required.`;
            |        }
            |
            |        return kind === 'message' && typeof error === 'string' ? error : null;
            |
            |    }
            |
            |
            |}
            |""".trimMargin())

    }


}

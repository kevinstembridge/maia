package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.SelectOptionsDef

/**
 * Renders a standalone Angular component that offers every record of a Selectable Entity in a Material select. It is a
 * form control (`formControlName`, `[formControl]`, `[formField]`) that shows display names and whose value is the id of
 * the picked record, or null once cleared. It shows the control's validation errors, a failure to load the list, and
 * that the current value is not in the list. Such a value is kept, and so submitted, until the user picks another.
 *
 * If the Entity is split (ADR-0020), it offers the list of the record whose id is its `sourceId` input, and is disabled
 * without one, when it says why it cannot show a choice that is set. A change of source clears the choice, unless the form sets a choice together with it, as it does when it
 * loads a record. A form that is loaded by hand must therefore not set the source after the choice, in a later render.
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

        if (selectOptionsDef.isSplit) {
            addImport("@angular/core", "Injector")
            addImport("@angular/core", "afterNextRender")
            addImport("@angular/core", "effect")
            addImport("@angular/core", "untracked")
            addImport("rxjs", "Subscription")
        }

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
            |$${sourceIdInput()}    protected readonly selectControl = new FormControl<string | null>(null);
            |
            |
            |    protected readonly options = signal<$$refDtoName[]>([]);
            |
            |
            |    protected readonly isLoading = signal($${!selectOptionsDef.isSplit});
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
            |$${sourceStateFields()}    private onChange: (value: string | null) => void = () => {};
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
            |$${loadOptions()}
            |
            |    }
            |
            |
            |    writeValue(value: string | null): void {
            |
            |$${noteChoiceSetByForm()}        this.selectControl.reset(value ?? null, { emitEvent: false });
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
            |$${applyDisabledState()}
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
            |$${missingChoiceMessages()}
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


    private fun missingChoiceMessages(): String = if (selectOptionsDef.isSplit) $$"""
        |        if (!this.isChoiceMissing()) {
        |            return [];
        |        }
        |
        |        return this.currentSourceId === null
        |            ? [`The current choice for ${this.label()} cannot be shown because the field it depends on is empty.`]
        |            : [`The current choice for ${this.label()} is no longer in the list.`];""".trimMargin()
    else $$"""
        |        return this.isChoiceMissing() ? [`The current choice for ${this.label()} is no longer in the list.`] : [];""".trimMargin()


    private fun sourceIdInput(): String = if (!selectOptionsDef.isSplit) "" else """
        |    /** The id of the ${splitByFieldName()} whose records are offered. The select is disabled without one. */
        |    readonly sourceId = input<string | null | undefined>(null);
        |
        |
        |""".trimMargin()


    private fun sourceStateFields(): String = if (!selectOptionsDef.isSplit) "" else """
        |    private readonly optionsService = inject(${selectOptionsDef.angularServiceClassName});
        |
        |
        |    /** The source whose list is offered, or is being loaded. */
        |    private currentSourceId: string | null = null;
        |
        |
        |    private isDisabledByForm = false;
        |
        |
        |    private readonly injector = inject(Injector);
        |
        |
        |    /** True from when the form sets another choice until the next render, by when a source set with it has arrived. */
        |    private isChoiceJustSetByForm = false;
        |
        |
        |""".trimMargin()


    private fun loadOptions(): String = if (selectOptionsDef.isSplit) {
        """
        |        // Stops waiting for the list of the previous source, so that a slow answer cannot replace a later one.
        |        effect(onCleanup => {
        |            const sourceId = this.sourceId() || null;
        |            const subscription = untracked(() => this.changeSource(sourceId));
        |            onCleanup(() => subscription?.unsubscribe());
        |        });
        |
        |    }
        |
        |
        |    private changeSource(sourceId: string | null): Subscription | null {
        |
        |        const previousSourceId = this.currentSourceId;
        |        this.currentSourceId = sourceId;
        |
        |        this.options.set([]);
        |        this.loadFailed.set(false);
        |        this.isLoading.set(sourceId !== null);
        |        this.applyDisabledState();
        |
        |        // Not when the form set the choice together with the source, as it does when it loads a record.
        |        if (previousSourceId !== sourceId && !this.isChoiceJustSetByForm && this.selectControl.value) {
        |            this.selectControl.setValue(null);
        |        }
        |
        |        if (sourceId === null) {
        |            return null;
        |        }
        |
        |        return this.optionsService.${selectOptionsDef.fetchFunctionName}(sourceId)${subscribeToOptions()}""".trimMargin()
    } else {
        "        inject(${selectOptionsDef.angularServiceClassName}).${selectOptionsDef.fetchFunctionName}().pipe(takeUntilDestroyed())${subscribeToOptions()}"
    }


    private fun noteChoiceSetByForm(): String = if (!selectOptionsDef.isSplit) "" else """
        |        // A form also writes back the choice made here, which says nothing about the source.
        |        if ((value ?? null) !== this.selectControl.value) {
        |            this.isChoiceJustSetByForm = true;
        |            afterNextRender(() => this.isChoiceJustSetByForm = false, { injector: this.injector });
        |        }
        |
        |""".trimMargin()


    private fun subscribeToOptions(): String = """
        |.subscribe({
        |            next: options => {
        |                this.options.set(options);
        |                this.isLoading.set(false);
        |            },
        |            error: err => {
        |                console.error(err);
        |                this.loadFailed.set(true);
        |                this.isLoading.set(false);
        |            }
        |        });""".trimMargin()


    private fun applyDisabledState(): String = if (selectOptionsDef.isSplit) {
        """
        |        this.isDisabledByForm = isDisabled;
        |        this.applyDisabledState();
        |
        |    }
        |
        |
        |    private applyDisabledState(): void {
        |
        |${enableOrDisable("this.isDisabledByForm || this.currentSourceId === null")}""".trimMargin()
    } else {
        enableOrDisable("isDisabled")
    }


    private fun enableOrDisable(disabledCondition: String): String = """
        |        if ($disabledCondition) {
        |            this.selectControl.disable({ emitEvent: false });
        |        } else {
        |            this.selectControl.enable({ emitEvent: false });
        |        }""".trimMargin()


    private fun splitByFieldName() = selectOptionsDef.splitByFieldDef!!.classFieldName


}

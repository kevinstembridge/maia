import {computed, effect, Signal, signal, untracked} from '@angular/core';


/** A card's issue-type choice: which of the project's issue types it counts. */
export interface IssueTypeSelection {
    /** Every issue type on offer, distinct and sorted. */
    readonly types: Signal<string[]>;
    /** The types counted: the viewer's choice, or the default. */
    readonly selected: Signal<string[]>;
    /** How many of the types on offer are not counted; 0 when all are. */
    readonly hiddenCount: Signal<number>;
    /** Whether the types counted are the default's, whatever the types hidden. */
    readonly isDefault: Signal<boolean>;
    isSelected(type: string): boolean;
    toggle(type: string): void;
    /** Back to the default selection. */
    reset(): void;
}


/**
 * Creates the issue-type selection of a card. [issueTypes] are the types on offer (duplicates are folded away and the
 * list sorted); [defaultTypes] is what is counted until the viewer chooses; the choice starts over with the default
 * whenever [resetOn] changes (another project). Must be called in an injection context, as it creates an effect.
 */
export function createIssueTypeSelection(
    issueTypes: Signal<readonly string[]>, defaultTypes: Signal<readonly string[]>, resetOn: Signal<unknown>
): IssueTypeSelection {

    const types = computed(() => [...new Set(issueTypes())].sort());

    // null means the default
    const chosen = signal<string[] | null>(null);
    const selected = computed(() => chosen() ?? [...defaultTypes()]);
    const hiddenCount = computed(() => types().filter(t => !selected().includes(t)).length);

    const isDefault = computed(() => {
        const counted = selected();
        const defaults = defaultTypes();
        return counted.length === defaults.length && defaults.every(t => counted.includes(t));
    });

    effect(() => {
        resetOn();
        untracked(() => chosen.set(null));
    });

    return {
        types,
        selected,
        hiddenCount,
        isDefault,
        isSelected: type => selected().includes(type),
        toggle: type => {
            const current = selected();
            chosen.set(current.includes(type) ? current.filter(t => t !== type) : [...current, type]);
        },
        reset: () => chosen.set(null),
    };

}

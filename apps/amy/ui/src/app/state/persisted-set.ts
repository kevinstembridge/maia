import {effect, signal, WritableSignal} from '@angular/core';


/**
 * A signal of a set of strings that the browser remembers under [storageKey] (in local storage), so it survives a reload.
 * Call from an injection context. Storage that is unavailable or holds something else leaves the set empty and unsaved.
 */
export function persistedSet(storageKey: string): WritableSignal<ReadonlySet<string>> {

    const chosen = signal<ReadonlySet<string>>(read(storageKey));
    effect(() => {
        const values = [...chosen()];
        try {
            // An empty choice is stored as nothing, so merely visiting a chart leaves no trace
            if (values.length === 0) {
                localStorage.removeItem(storageKey);
            } else {
                localStorage.setItem(storageKey, JSON.stringify(values));
            }
        } catch {
            // Storage full or blocked: the choice lasts until the page closes
        }
    });
    return chosen;

}


function read(storageKey: string): ReadonlySet<string> {

    try {
        const parsed: unknown = JSON.parse(localStorage.getItem(storageKey) ?? '[]');
        return new Set(Array.isArray(parsed) ? parsed.filter((v): v is string => typeof v === 'string') : []);
    } catch {
        return new Set();
    }

}

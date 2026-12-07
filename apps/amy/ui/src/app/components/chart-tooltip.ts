/**
 * The tooltip options the dashboard's chart cards share. Interactive, so the pointer can move from the marker onto the
 * tooltip (to click a link or button in it). No arrow and a 6px offset instead of the default 12px, or the tooltip
 * closes while the pointer crosses the gap.
 */
export const INTERACTIVE_TOOLTIP = {
    interaction: {enabled: true},
    showArrow: false,
    position: {anchorTo: 'node' as const, placement: ['top', 'bottom', 'right', 'left'] as Array<'top' | 'bottom' | 'right' | 'left'>, offset: 6},
};


/**
 * The tooltip heading of a chart week: the title, and an icon button that opens the week's tickets. The tooltip is HTML
 * outside the card's view, so the card finds the button on a document click by its [dataAttribute], whose value is the
 * week's Monday. Styled by `.chart-tooltip-heading` and `.chart-tooltip-details` in styles.scss.
 */
export function weekTooltipHeading(title: string, monday: string, dataAttribute: string, testId: string): string {
    return `<div class="ag-charts-tooltip-heading chart-tooltip-heading">`
        + `<span>${escapeHtml(title)}</span>`
        + `<button type="button" class="chart-tooltip-details" data-testid="${testId}"`
        + ` ${dataAttribute}="${monday}" aria-label="Show the tickets counted this week">`
        + `<svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="currentColor">`
        + `<path d="M3 5h2v2H3zm4 0h14v2H7zM3 11h2v2H3zm4 0h14v2H7zM3 17h2v2H3zm4 0h14v2H7z"/></svg>`
        + `</button></div>`;
}


/** Jira summaries are user text going into tooltip HTML. */
export function escapeHtml(text: string): string {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

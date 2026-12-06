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


/** Jira summaries are user text going into tooltip HTML. */
export function escapeHtml(text: string): string {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

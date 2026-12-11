# 01: Cycle Time chart becomes a shared chart

**What to build:** the Cycle Time card's chart, options menu, release and date marker overlays, help dialog and ticket dialog move into one chart component that takes "which start moment to use" as an input. Cycle Time passes its current start moment in, so nothing changes for users. This prepares the Lead Time card (ticket 05), which will reuse the component with a different start moment. See the spec's "One shared chart" decision.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The Cycle Time card looks and behaves exactly as before: issue-type filter, date range and quick options, percentile lines, releases, date markers, help dialog, clickable points
- [ ] The shared chart takes the start moment as an input rather than hard-coding it, and Cycle Time's own card is thin
- [ ] The existing Cycle Time Playwright scenarios and unit specs pass without being edited
- [ ] Test ids and help text stay configurable per card, so a second card can have its own

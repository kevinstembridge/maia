# 05: Lead Time card

**What to build:** a Lead Time card on the project dashboard, placed right after Cycle Time, that is the Cycle Time chart in every respect except where the clock starts. Lead time runs from an issue's first entry into any Backlog column to its most recent entry into the Done column; an issue that never entered a Backlog column starts where its Cycle time starts. The card reuses the shared chart from ticket 01, so it has the same scatter and percentile lines, issue-type filter, date range and quick options, release dates and date markers, help dialog and clickable points, with its own test ids and help text. If any Backlog column is no longer on the board, the Lead Time card shows the "board changed" message while the other charts carry on. See the spec's Lead time definition and the glossary.

**Blocked by:** 01 (shared chart), 03 (roles at creation), 04 (settings and board-changed cases).

**Status:** ready-for-agent

- [ ] Chart data carries each issue's first entry into any Backlog column (absent when it never entered one), and its version is bumped; consumers tolerate absent fields from older cached data
- [ ] Lead time is correct for an issue that entered a Backlog column, one that skipped every Backlog column, one that skipped every Started column, and a reopened one
- [ ] The Lead Time card appears right after Cycle Time and behaves like it in every respect except the start
- [ ] Its help dialog explains Lead time and how it is calculated, and states how it differs from Cycle time
- [ ] A missing Backlog column replaces only the Lead Time chart with the "board changed" message
- [ ] Black-box tests assert the Lead time start moments from chart data; Playwright covers the card, its filters, its overlays and the message

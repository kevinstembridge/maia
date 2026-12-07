# 01: Throughput card shows weekly completions

**What to build:** A Throughput card on the project dashboard, third in order (Ageing, Correctness, Throughput, Cycle time). It shows one column per Monday–Sunday week across the dashboard date range, each column being the **Throughput** for that week (see `GLOSSARY.md`) in the viewer's time zone. An issue counts in the week of its most recent entry into the Done column or a later one; off-board issues count; a reopened issue is not counted until it re-enters Done; issues that have not reached Done are excluded. In this slice the card counts every issue type except Bug (compared case-insensitively) as a fixed default; there is no filter yet. Weeks with no completions are real zero-height columns. The y-axis starts at 0 with whole-number ticks. The current, unfinished week is drawn in a lighter fill. When nothing in the range was completed the card shows "No issues completed in this date range". The card follows the dashboard date range and quick options, exposes a hidden accessible table of weeks and counts (with an in-progress flag), and the date range header wording is extended to cover Throughput. Front-end only: the existing chart data already carries what is needed, so no backend or chart-data version change. Reuse the Correctness card's weekly bucketing and hidden-table pattern where possible.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The Throughput card appears third on the dashboard
- [ ] One column per Monday–Sunday week over the date range, counted by most recent Done-or-later entry in the viewer's time zone
- [ ] Off-board issues count; reopened issues are not counted until they re-enter Done; unfinished issues are excluded
- [ ] Bug issues (any case) are excluded and every other type is counted
- [ ] Zero-completion weeks are zero-height columns; the y-axis starts at 0 with whole-number ticks
- [ ] The in-progress week is drawn lighter and flagged in the hidden table
- [ ] Empty range shows "No issues completed in this date range"
- [ ] Date range and quick options limit the weeks and counted dates
- [ ] The date range header wording covers Throughput
- [ ] Dashboard browser test cases cover the above, using the fake Jira

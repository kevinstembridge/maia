# 02: Choose which issue types Throughput counts

**What to build:** The Throughput card gets its own options menu with an issue-types submenu, the same pattern as the Ageing and Cycle time cards, so the viewer can choose which issue types the chart counts. The default selection is every issue type except Bug (case-insensitive); a project with no Bug type starts with every type selected. A badge on the options button and a summary line ("Showing N of M issue types") show whenever the selection differs from "all types", including the default. The summary line's action is labelled "Reset" and restores the default (Bug off), not "all types". The selection belongs to the card alone, so changing it does not affect the Ageing or Cycle time cards. It resets to the default when the project changes and survives a refresh of the dashboard data. The fixed Bug exclusion from ticket 01 is replaced by this selection.

**Blocked by:** 01: Throughput card shows weekly completions.

**Status:** ready-for-agent

- [ ] The card's options menu lists the project's issue types as checkable items
- [ ] The default excludes Bug (any case); a project without a Bug type starts with all types selected
- [ ] Choosing types changes the weekly counts accordingly
- [ ] The badge and "Showing N of M issue types" summary appear whenever the selection is not "all types", including the default
- [ ] "Reset" restores the default (Bug off)
- [ ] The selection is independent of the Ageing and Cycle time cards
- [ ] The selection resets on project change and is kept across a data refresh
- [ ] Dashboard browser test cases cover the above

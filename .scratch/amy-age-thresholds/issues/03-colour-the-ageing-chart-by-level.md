# 03: Colour the Ageing chart by level

**What to build:** Ageing chart markers are coloured by the Age threshold their Age has reached in their column: green (healthy, below Warning), yellow (Warning), orange (Overdue) or red (Critical). A level starts exactly at its threshold. Columns with no stored row use the defaults. A marker holding several issues has one colour because they share column and Age. The level is also given in words: the tooltip heading adds it for non-healthy markers (for example "12 days in column · Overdue"), and the hidden table that screen readers and tests read gains a level column and a `data-level` attribute (healthy, Warning, Overdue or Critical). After an admin saves new thresholds, the chart recolours from the save's response without a Jira refetch. The issue-type filter does not affect thresholds.

**Blocked by:** 01 (Read-only Age thresholds with defaults), 02 (Project admins edit and save thresholds)

**Status:** ready-for-agent

- [ ] Markers are green below Warning, yellow from Warning, orange from Overdue and red from Critical, using the column's stored thresholds or the defaults
- [ ] An Age exactly at a threshold takes that level; one day below does not
- [ ] A marker holding several issues has one colour
- [ ] The tooltip heading includes the level in words for Warning, Overdue and Critical markers; a healthy marker's tooltip is unchanged
- [ ] Each row of the hidden table has a level and a `data-level` attribute (healthy, Warning, Overdue or Critical)
- [ ] After saving thresholds, the chart recolours without a Jira refetch
- [ ] The issue-type filter does not change any threshold or level
- [ ] Playwright tests cover levels at their boundaries, the tooltip text, the hidden table's levels, and the recolour after a save

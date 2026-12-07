# 03: Open a week's issues from the Throughput chart

**What to build:** Hovering a Throughput column shows a tooltip with the week (or "week in progress" for the current week) and the number of issues completed, plus an icon. The tooltip uses the shared interactive tooltip configuration (hover-able, 6px offset, placed so a click still reaches the column) and the shared HTML escaping. The icon, or a click on a column, opens a dialog listing the issues behind that column, each with key, summary and a Jira link, sorted by local completion day then key. The dialog lists only issues of the currently selected types (the Bug-off default from ticket 01, and the viewer's choice once ticket 02 lands). A zero-count week offers no dialog. Reuse the Correctness week dialog, generalising it if that is the smaller change.

**Blocked by:** 01: Throughput card shows weekly completions.

**Status:** ready-for-agent

- [ ] The tooltip shows the week (or "week in progress") and the count, with an icon
- [ ] The tooltip can be reached with the mouse and sits 6px clear of the column
- [ ] The icon and a column click both open the dialog
- [ ] The dialog lists the week's counted issues with key, summary and a working Jira link, sorted by completion day then key
- [ ] The dialog follows the card's current issue-type selection
- [ ] A zero-count week opens no dialog
- [ ] Dashboard browser test cases cover the above

# 04: Open a week's full ticket list in a dialog

**What to build:** From a Correctness point the user can open a dialog listing every ticket that week counted, either with an icon in the tooltip or by clicking the point. The dialog is titled with the week and its percentage, and has two groups, "Non-bugs finished (n)" and "Bugs logged (n)". Each row shows the issue key as a Jira link that opens in a new tab, the summary, and the date that counted the ticket (finished date for a non-bug, logged date for a bug). Each group is sorted by date counted, oldest first, then by key. The dialog scrolls when the list is long and has a Close button. See `spec.md`.

**Blocked by:** 03: Hover a point to see the week's summary.

**Status:** ready-for-agent

- [ ] The tooltip has an icon that opens the dialog for that week
- [ ] Clicking a point opens the same dialog
- [ ] The title shows the week and its percentage, and the group headings show correct counts
- [ ] Each row has a Jira link, summary and date counted, in the stated order
- [ ] A long list scrolls inside the dialog and Close dismisses it
- [ ] The tickets listed match the counts in the tooltip and the hidden table

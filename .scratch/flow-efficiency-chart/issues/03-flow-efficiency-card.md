# 03: Flow efficiency card: weekly line and summary

**What to build:** A Flow efficiency card on the project dashboard, placed in the dashboard's card order (after the Lead Time card, which follows Cycle Time; Cycle Time and Lead Time share an elapsed-time chart component, which this card does not need to reuse). It plots Weekly flow efficiency as a 0 to 100% line and shows one whole-range summary figure. Each issue's active and waiting time is summed over every column visit between its Cycle time start and its most recent entry into the Done column. Triage and Backlog time, including a return to one inside that window, counts toward neither side. A week's value is total active over total active plus waiting for issues finishing that week, not an average of ratios. Issues with no active or waiting time are left out. A week with no counted issues leaves a gap. The card follows the dashboard's date range and issue-type filter. With no waiting columns marked it shows a prompt pointing to the project settings and no chart.

**Blocked by:** 02.

**Status:** ready-for-agent

- [ ] Known fixture issues give exact weekly values and an exact summary figure.
- [ ] A bouncing issue counts every visit; a Backlog return inside the window is excluded.
- [ ] An issue with no active or waiting time is left out; an empty week is a gap, not 0%.
- [ ] Changing the date range or issue types changes the line.
- [ ] With no waiting columns marked, the prompt shows and no chart is drawn.
- [ ] The card appears in the expected place in the dashboard card order.
- [ ] Covered in `DashboardPlaywrightTest`, with page objects in the project test pages. (deleted in commit 15d001ec2; no Playwright test covers this now)

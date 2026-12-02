# 03: Percentile lines on the cycle time chart

**What to build:** The cycle time chart draws four horizontal percentile lines, P50, P70, P85 and P95, each labelled with its percentile and its value in days, so a team lead can see how long most work takes. Each value is the nearest-rank percentile of the plotted cycle times, which means it is an actual observed number of days: with the times sorted ascending, the P-th percentile is the value at rank ceil(P / 100 x N). The lines are drawn only when five or more points are plotted; with fewer, a short note on the card says there are too few points for percentile lines. They are worked out in the browser from the points currently plotted.

**Blocked by:** 02: Cycle time scatter and the "never in progress" count.

**Status:** ready-for-agent

- [ ] With five or more plotted points the four lines are drawn across the chart, each labelled "P50", "P70", "P85" and "P95" with its value in days
- [ ] Values are nearest-rank: each equals one of the plotted cycle times, and the rank is ceil(P / 100 x N)
- [ ] With fewer than five plotted points no lines are drawn and a note explains why
- [ ] Playwright test on the LA-shaped site (eleven finished issues) checks the four lines, labels and values against the expected nearest-rank numbers
- [ ] Playwright test on the edge board (fewer than five finished issues) checks that no lines are drawn and the note shows
- [ ] The ageing card has no percentile lines
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

# 05: Forecast card, not enough history and bad input

**What to build:** The Forecast card refuses to forecast when it would mislead. When the Forecast window has fewer than 4 weeks, or every week in it has zero Throughput, it shows an empty state naming the problem and which filter to widen (for example "Only 3 weeks of history: widen the date range"). It also rejects an input that is out of range, a date before the Forecast start or an issue count below 1, with a clear message instead of a result.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] Fewer than 4 weeks in the window shows the empty state naming the date range
- [ ] A window of only zero weeks shows the empty state naming the date range and the issue types
- [ ] A date in the past, and an issue count below 1 once ticket 03 has landed, show a message and no result
- [ ] Vitest tests cover the history guard's two conditions as pure behaviour
- [ ] Playwright test covers the empty state and a rejected input

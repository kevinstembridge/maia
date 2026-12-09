# 05: Forecast card, not enough history and bad input

**What to build:** The Forecast card refuses to forecast when it would mislead. When the Forecast window has fewer than 4 weeks, or every week in it has zero Throughput, it shows an empty state naming the problem and which filter to widen (for example "Only 3 weeks of history: widen the date range"). It also rejects an input that is out of range, a date before the Forecast start or an issue count below 1, with a clear message instead of a result.

**Blocked by:** 02

**Status:** resolved

- [x] Fewer than 4 weeks in the window shows the empty state naming the date range
- [x] A window of only zero weeks shows the empty state naming the date range and the issue types
- [x] A date in the past shows a message and no result
- [ ] An issue count below 1 shows a message and no result (not done here: ticket 03 owns rejecting a count below 1)
- [x] Vitest tests cover the Forecast window guard's two conditions as pure behaviour
- [x] Playwright test covers the empty state and a rejected input

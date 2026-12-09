# 01: Share the weekly Throughput derivation

**What to build:** The weekly Throughput counting that lives inside the Throughput card becomes a pure function with no Angular, usable by any card. Given the chart data, a date range and a set of issue types, it returns the Throughput for each Monday-to-Sunday week in the browser's time zone, counting each issue in the week of its most recent entry into the Done column or a later one. The Throughput card uses it and looks and behaves exactly as before. This is a prefactor for the Forecast card (see `../spec.md`).

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] The Throughput card uses the extracted function and its existing Playwright test still passes unchanged
- [ ] Vitest unit tests (a new seam in `apps/amy/ui`, whose vitest setup already exists) cover the date range, the issue-type set, zero weeks kept as real weeks, an issue reopened since being counted only in its latest Done week, and an issue with no Done entry not counted
- [ ] The extracted function never reads the current time itself, so tests are deterministic

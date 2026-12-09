# 04: Forecast card, issue-type menu

**What to build:** The Forecast card gets its own issue-type menu, copying the Throughput card's menu and default: every issue type but Bug (all types when the project has no Bug). Only issues of the chosen types count toward Throughput in the Forecast window. The result updates as the types change. The date range remains the only input shared across the dashboard.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] The card has an issue-type menu listing every type the project's issues have, defaulting to every type but Bug
- [ ] Changing the chosen types changes the forecast in both modes
- [ ] The Forecast card's choice and the Throughput card's choice are independent
- [ ] Playwright test covers excluding and including a type, and a date-range change, showing the result change

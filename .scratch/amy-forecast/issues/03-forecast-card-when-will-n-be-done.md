# 03: Forecast card, "When will N be done"

**What to build:** The Forecast card gains a mode toggle and a second mode, "When will N be done". The user enters a number of issues, and the card shows, for each Confidence level, the week-ending Sunday by which that share of trials had finished that many issues, counting weeks from the Forecast start. Results are week-ending dates, never a specific day. Each trial stops at 104 weeks. If more than 5% of trials hit that cap, the Confidence levels beyond it show "not reached within 2 years".

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] A toggle switches between "How many by date" and "When will N be done", each with its own input
- [ ] In "when" mode the four Confidence levels show week-ending dates in the chart and in text
- [ ] A window with very low throughput shows "not reached within 2 years" for the levels beyond the cap and nothing misleading for the rest
- [ ] Vitest tests: constant throughput gives known week-ending dates; the 104-week cap and the 5% rule; identical seed and inputs give identical output
- [ ] Playwright test covers switching modes and the result in "when" mode

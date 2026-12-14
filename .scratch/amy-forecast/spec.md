# Amy Monte Carlo forecast

Status: ready-for-agent

## Problem Statement

A user of an Amy project can see how many issues were finished each week (Throughput) but cannot answer the questions they are actually asked: "how many issues will we finish by this date?" and "when will these N issues be done?". They guess from the chart, with no sense of how likely any answer is.

## Solution

A new **Forecast** card on the project dashboard gives a Monte Carlo forecast built from the project's own weekly Throughput. The user picks a mode ("How many by date" or "When will N be done"), types a date or an issue count, and sees the result at 50, 70, 85 and 95 percent Confidence levels, both as text and marked on a chart. The forecast uses the dashboard's date range and the card's own issue-type menu, runs instantly in the browser, and says plainly when there is not enough history to forecast.

Terms (Monte Carlo forecast, Forecast window, Forecast start, Confidence level, Throughput) are defined in `GLOSSARY.md`.

## User Stories

1. As a project member, I want a Forecast card on the project dashboard, so that I can answer delivery questions without leaving the dashboard
2. As a project member, I want to ask "how many issues will be done by a date", so that I can set expectations for a deadline
3. As a project member, I want to ask "when will N issues be done", so that I can give a delivery date for a known amount of work
4. As a project member, I want to switch between the two modes on the card, so that I can ask either question from the same place
5. As a project member, I want the result shown at 50, 70, 85 and 95 percent Confidence levels, so that I can choose how much risk to accept
6. As a project member, I want the Confidence levels marked on a chart, so that I can see how the outcomes are spread
7. As a project member, I want the Confidence level values shown as text beside the chart, so that I can read exact numbers and quote them
8. As a project member, I want "how many by date X" to count whole weeks from the Forecast start through the week containing X, so that the result matches the weekly data it is built from
9. As a project member, I want "when" results shown as a week-ending date, so that I am not given false day-level precision
10. As a project member, I want a note saying the forecast starts the week of the next Monday, so that I understand why this week is not counted
11. As a project member, I want the forecast to respect the dashboard's date range, so that I control how much history it learns from
12. As a project member, I want the last 12 complete weeks used until I choose a date range, and the card to say which window it uses, so that I get a sensible forecast by default
13. As a project member, I want the current partial week left out of the history, so that an unfinished week does not drag the numbers down
14. As a project member, I want weeks with no finished issues counted as real samples, so that quiet weeks are reflected honestly
15. As a project member, I want an issue-type menu on the card with the same default as the Throughput card (every type but Bug), so that bugs do not inflate a feature forecast and the cards behave consistently
16. As a project member, I want the forecast to update when I change the date range, the issue types, or the input, so that I can explore scenarios without a refresh
17. As a project member, I want the same inputs to always give the same numbers, so that the forecast does not jitter when I re-render or change something unrelated
18. As a project member, I want a clear message when the Forecast window has fewer than 4 weeks, so that I know why there is no forecast and to widen the date range
19. As a project member, I want a clear message when every week in the window had no finished issues, so that I know to widen the range or the issue types
20. As a project member, I want "when" to stop at 260 weeks (5 years), so that a forecast with almost no throughput does not run forever
21. As a project member, I want levels that cannot be reached within 5 years to say "not reached within 5 years", and a result more than 2 years out to carry a caution that it is only a rough guide, so that I am not shown a misleading date
22. As a project member, I want an input that is out of range (a date in the past, an issue count below 1) rejected with a clear message, so that I do not read a meaningless result
23. As a project member, I want the forecast to run in the browser over the data already loaded, so that it responds instantly and needs no refresh from Jira
24. As a maintainer, I want the weekly Throughput derivation shared between the Throughput and Forecast cards, so that both always count the same issues the same way
25. As a maintainer, I want the forecast run to be a pure function of its inputs and a seed, so that it can be tested with exact expected values
26. As a maintainer, I want the Forecast card registered with one entry in the dashboard card list, so that adding it does not change the dashboard page

## Implementation Decisions

- **Modes:** both "how many" (issues done by a date) and "when" (the week in which N issues are done).
- **Sample:** weekly Throughput only. Per-issue Cycle time is not resampled.
- **Window:** the dashboard date range once the user has chosen one (`DashboardDateRange.explicitlyApplied`; the dashboard's initial 90-day range does not count, nor does returning to it), else the last 12 complete Monday-to-Sunday weeks in the browser's time zone. The current partial week is excluded; zero weeks are included.
- **Issue types:** the Forecast card has its own issue-type menu, defaulting to every type but Bug (all types when there is no Bug), exactly as the Throughput card does. The date range is the only shared input (`DashboardDateRange`).
- **Shared derivation:** the weekly Throughput counting that now lives inside the Throughput card is extracted into a pure function that both cards use. The Throughput card's behaviour must not change.
- **Forecast module (`forecast-monte-carlo`):** a pure module with no Angular. Inputs: weekly Throughput counts, mode and its parameter, a seed. Output: results at Confidence levels 50, 70, 85 and 95 from 10,000 trials. "How many" reports the count reached or exceeded in at least that share of trials. "When" reports the week-ending Sunday by which that share of trials had finished N issues.
- **Whole weeks and Forecast start:** the Forecast start is the Monday after today. The current week is neither history nor forecast. "How many by date X" counts weeks from the Forecast start through the week containing X. Results are labelled with week-ending dates, never a specific day.
- **Guards:** forecasting needs at least 4 weeks in the window and at least one non-zero week; otherwise the card shows an empty state naming the problem and which filter to widen. "When" trials cap at 260 weeks (5 years); if more than 5% of trials hit the cap, levels beyond it show "not reached within 5 years", and when none finish the chart is replaced by a sentence giving the average weekly Throughput and saying the work would take more than 5 years. A level more than 2 years out is shown with a caution that it is a rough guide.
- **Fixed parameters:** Confidence levels 50/70/85/95 and 10,000 trials, not user-configurable. The random number generator is seeded from the window and inputs, so results are stable.
- **Where it runs:** in the browser over the already-loaded chart-data store. No new endpoint, no persistence, no change to the chart-data DTO. ADR-0009 already puts filtering and plotting in the browser, so no new ADR.
- **UI:** one new card in the dashboard's card list (one component and one entry), using ag-charts-community (ADR-0012): mode toggle, date or count input, result chart with Confidence level markers, values as text, and the Forecast start note. No separate page, no saved scenarios.
- **Left to the implementer:** input validation details (past date, count below 1) and whether the result chart is a histogram or a cumulative curve.

## Testing Decisions

- A good test checks external behaviour only: given weekly counts, mode, input and seed, the numbers returned; given a dashboard state, what the card shows. It never inspects internal signals or helper calls.
- **Seam 1, pure forecast module (vitest):** weekly Throughput derivation and the forecast run. Cases include a constant-throughput window with known answers, a window with zero weeks, a reopened issue counted in its latest Done week, the issue-type and date-range filters, the current week excluded, insufficient history (fewer than 4 weeks, all zero), the 260-week cap and the 5% rule, and identical output for identical seed and inputs. Prior art: `props-dashboard-filtering.spec.ts` in the maia-ui workspace; `apps/amy/ui` has no spec files yet, though vitest is configured.
- **Seam 2, Playwright (existing):** `DashboardPlaywrightTest` (deleted in commit 15d001ec2; this seam has no tests today) and the project dashboard page object, against the fake Jira. Cover both modes, a date-range change, an issue-type change and the empty state. The existing Throughput Playwright test is the regression check for the extraction.
- No backend tests, because there is no backend change.

## Out of Scope

- Cycle-time resampling and work-in-progress-aware forecasts.
- User-set trial count or Confidence levels.
- Saved scenarios, or a separate Forecast page.
- Per-issue-type forecasts shown side by side.
- Any backend change, endpoint or persistence.

## Further Notes

- Glossary terms were added to `GLOSSARY.md` while designing this: Monte Carlo forecast, Forecast window, Forecast start, Confidence level.
- The implementation is split into five tickets in `issues/`, in dependency order: 01 share the weekly Throughput derivation; 02 "How many by date"; then 03 "When will N be done", 04 issue-type menu and 05 not-enough-history guards, which can run in parallel after 02.

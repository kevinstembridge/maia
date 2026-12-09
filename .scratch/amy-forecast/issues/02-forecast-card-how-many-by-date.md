# 02: Forecast card, "How many by date"

**What to build:** A Forecast card on the project dashboard, registered with one entry in the dashboard's card list, that answers "how many issues will be done by this date". The user enters a date. The card runs a Monte Carlo forecast over the Forecast window (the shared dashboard date range, or the last 12 complete weeks when none is set; current partial week excluded; zero weeks kept; the Throughput card's default issue types, with no menu yet). It shows the 50, 70, 85 and 95 percent Confidence levels as text and marks them on an ag-charts-community chart (ADR-0012), and a note "forecast starts week of <Forecast start>". Weeks are counted from the Forecast start through the week containing the date. The simulation is a pure seeded module (10,000 trials, seed derived from the window and input) so identical inputs give identical numbers. A result is the count reached or exceeded in at least that share of trials. Browser only: no endpoint, persistence or DTO change. See `../spec.md` and `GLOSSARY.md`.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] The card appears on the dashboard, registered by one entry in the card list
- [ ] Entering a date shows the four Confidence level values as text, the chart with them marked, and the Forecast start note
- [ ] Changing the dashboard date range changes the Forecast window and the result
- [ ] Vitest tests of the simulation: a constant-throughput window gives the known answer at every level; identical seed and inputs give identical output; levels never increase as confidence rises; the current week is not in the window and the Forecast start is the next Monday
- [ ] Playwright test (existing dashboard seam, fake Jira) covers entering a date, the values shown, and a date-range change

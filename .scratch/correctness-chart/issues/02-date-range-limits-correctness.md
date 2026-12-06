# 02: Dashboard date range limits Correctness

**What to build:** The dashboard's date range, including its quick options, now limits the Correctness weeks plotted. Each ticket is placed by its counted date (logged date for a bug, most recent Done date for a non-bug), and only tickets whose counted date is inside the range, both ends inclusive in whole days in the browser's time zone, are counted, so an edge week counts only what the range covers. The range's wording in the dashboard header and its dialog changes from "Finished between" to "Date range", because it no longer applies only to finished issues. When the range holds nothing at all, the card shows "No issues finished or bugs logged in this range." A single empty week is still just a gap. See `spec.md`.

**Blocked by:** 01: Correctness card shows a weekly line.

**Status:** ready-for-agent

- [ ] Changing the range to a quick option or custom dates changes which weeks Correctness plots
- [ ] A ticket outside the range is not counted even when its week is partly inside the range
- [ ] The header and the range dialog say "Date range", and the existing range tests are updated to match
- [ ] An empty range shows "No issues finished or bugs logged in this range."
- [ ] The Cycle time chart still follows the same range and is otherwise unchanged

# 03: Hover a point to see the week's summary

**What to build:** Hovering a Correctness point shows an interactive tooltip with the week, the percentage and the two counts behind it, for example "Week of 1 Jun, 80%, 12 non-bugs finished, 3 bugs logged". The tooltip is anchored to the marker with no gap, as the Ageing tooltip is, so the pointer can move onto it without it closing. See `spec.md`.

**Blocked by:** 01: Correctness card shows a weekly line.

**Status:** ready-for-agent

- [ ] Hovering a point shows the week, the percentage, the non-bug count and the bug count
- [ ] The tooltip stays open when the pointer moves from the marker onto it
- [ ] The figures in the tooltip match the card's hidden table for that week

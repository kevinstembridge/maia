# 01: Dashboard builds its cards from a list

**What to build:** The project dashboard is assembled from a single list of card definitions instead of naming the ageing card directly, so a new chart is one component plus one entry in the list (amy spec section 7.5). The ageing card moves onto the list with no change in what it shows or does. On a large viewport the dashboard lays its cards out in two columns at half width each, using the existing large-viewport breakpoint, and below that they stack. This is the prefactor that makes the cycle time card easy to add.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The dashboard renders its cards by iterating one list of card definitions; the ageing card is one entry on that list
- [ ] The ageing card behaves exactly as before: same points, tooltip, click-through, filters, "not on the board" count, empty state, error banner and retry
- [ ] On a large viewport a card takes half the dashboard's width, so two cards would sit side by side; on a smaller viewport cards stack one per row
- [ ] Adding a card needs only a new component and one new list entry, with no change to the dashboard's own template logic
- [ ] The slice 1 dashboard Playwright tests and the end-to-end journey pass unchanged (a layout test for the half-width rule may be added)
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

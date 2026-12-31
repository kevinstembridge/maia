# 06: Blotters follow the Styling contract and fit the window

**What to build:** A blotter page fills the window without making the page itself scroll. Generated blotters no longer assume Tailwind, and an application can restyle the toolbar, grid and error message. This covers AG Grid, history, timeline and Material table blotters.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done.

**Blocked by:** 05: Page frame and page actions follow the Styling contract

**Status:** ready-for-agent

- [ ] Blotters carry classes for the component kind, the blotter's name, the toolbar, the grid and the load error
- [ ] Generated blotters have no utilities, inline styles or `color` attributes
- [ ] Material table blotters have classes for the table and for clickable rows, and their stylesheet renderer is gone
- [ ] By default the grid fills the height left below the page header, with and without a toolbar. A blotter used inside another page keeps a usable height
- [ ] The AG Grid theme is still supplied by the application
- [ ] The chips cell renderer follows the contract and has no component styles
- [ ] Amy's hand-written pages no longer depend on `flex` and `ms-auto`, and Showcase and Amy drop their stand-ins for Tailwind classes
- [ ] Renderer tests pin the class names for each kind of blotter
- [ ] A Showcase browser test shows that a blotter page does not scroll
- [ ] The docs page lists the classes added here, and says that an application without the defaults must give blotters a height
- [ ] Showcase, Amy and Little Aircraft are regenerated, and their tests pass

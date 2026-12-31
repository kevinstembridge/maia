# 05: Page frame and page actions follow the Styling contract

**What to build:** The title and frame of every generated page are the application's to style, and the buttons of a page sit in one container that the application can place as a group.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done.

**Blocked by:** 01: Detail views follow the Styling contract

**Status:** ready-for-agent

- [ ] The page layout component carries `maia-page`, `maia-page-title` and `maia-page-content`, and has no component styles
- [ ] The page id that tests rely on is unchanged
- [ ] The Blotter, History, Timeline and Edit buttons of a detail page are in one `maia-page-actions` container, and those of history and timeline pages are treated the same way
- [ ] That container comes straight after the title in the markup, before the content, so that the tab order matches buttons shown beside the title
- [ ] The containers around forms on create and edit pages follow the contract
- [ ] The Default stylesheet covers the page frame and actions, and the title looks as it does today
- [ ] Amy's hand-written pages no longer depend on `page-content`, and no app keeps a global rule for it
- [ ] Renderer tests pin the class names
- [ ] The docs page lists the classes added here
- [ ] Showcase, Amy and Little Aircraft are regenerated, and their tests pass

# 01: Detail views follow the Styling contract

**What to build:** A generated detail view carries only `maia-*` classes, and looks tidy in any application that includes the Default stylesheet. An application restyles it with an ordinary rule in its own stylesheet, without regenerating. This is the first full path through the contract, so it also sets up the Default stylesheet in `maia-ui` and the docs page that later tickets extend.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Generated detail views carry classes for the component kind, the Entity, each row and its field, the label, the value and the loading state
- [ ] Detail rows are direct children of the element with `maia-detail-view`, so that CSS can lay them out as a grid
- [ ] Read-only rows in edit forms use the same detail row classes
- [ ] The short id component follows the contract and has no component styles
- [ ] `maia-ui` exports the Default stylesheet, and an application includes it with one Sass `@use`
- [ ] All rules of the Default stylesheet are in the cascade layer `maia`, with colours and fonts only from Material's system variables
- [ ] Showcase, Amy and Little Aircraft include the Default stylesheet and drop the global detail view rules it replaces
- [ ] Little Aircraft declares its layer order with `maia` after Tailwind's `base` and before `utilities`, in a file that is included before every other stylesheet, and a Tailwind utility still beats a default
- [ ] A renderer test pins the class names as literals, including a field and an Entity with names of several words
- [ ] A Showcase browser test shows that a default applies to a detail view, and that an ordinary Showcase rule beats a default
- [ ] Showcase page objects that used the old detail view names use the new ones
- [ ] A docs page explains how names are derived, how to include, override or leave out the defaults, and the layer order for Tailwind, and lists the classes so far. It says that the order must be declared before anything else is included, and that an application's own reset must be in a layer before `maia`
- [ ] Showcase, Amy and Little Aircraft are regenerated, and their tests pass

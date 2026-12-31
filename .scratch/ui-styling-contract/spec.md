# Styling contract for generated UI

Status: ready-for-agent

Part 1 of 3. The other parts depend on it: `dashboard-styling` (this repo) and `ui-design` (the mahana repo).

## Problem Statement

As an application developer, I cannot give generated screens my own styling and layout. The generated markup mixes semantic classes, Tailwind utilities, Bootstrap names, inline styles and per-component stylesheets, so some of it can be restyled only by redefining a utility class or fighting Angular's style encapsulation, and some not at all. Applications without Tailwind have to write stand-ins for its classes. Little Aircraft has no styles for several of the generated classes, so its forms look unfinished.

## Solution

Generated components carry only semantic classes, the **Styling contract** (see `GLOSSARY.md` and ADR-0021), and the application styles them from its own global stylesheet. An optional **Default stylesheet** in `maia-ui` gives every generated screen a tidy basic layout, and any ordinary application rule overrides it. Showcase, Amy and Little Aircraft all move to the contract in one change.

## User Stories

1. As an application developer, I want generated components to carry semantic classes, so that I can style them without knowing how the Generator works.
2. As an application developer, I want to change the styling without regenerating, so that design work is quick.
3. As an application developer, I want a class for each kind of component, so that one rule can style all forms, detail views or blotters.
4. As an application developer, I want a class for the Entity or form, so that I can lay out one form differently.
5. As an application developer, I want a class for each field, so that I can set the width or column span of a single field.
6. As an application developer, I want every form field in its own wrapper, so that it behaves as one item in a grid.
7. As an application developer, I want the date and time inputs of one field to share a wrapper, so that they stay together.
8. As an application developer, I want selects and typeaheads to lay out like any other field, so that I need no special rules for them.
9. As an application developer, I want each detail row to identify its field, so that I can emphasise or hide one.
10. As an application developer, I want classes on form actions, submit buttons and cancel buttons, so that I can place and style them.
11. As an application developer, I want the action buttons of a page in one container, so that I can move them as a group.
12. As an application developer, I want classes on error messages at form and field level, so that errors match my application.
13. As an application developer, I want classes on the many-to-many entry controls, so that they can be laid out too.
14. As an application developer, I want generated dialogs to carry the same form classes as pages, so that both look alike.
15. As an application developer, I want an optional Default stylesheet, so that a new application looks tidy with one line.
16. As an application developer, I want my ordinary rules to beat the defaults whatever their specificity, so that I never need `!important`.
17. As an application developer, I want to leave the defaults out, so that I can start from nothing.
18. As an application developer, I want the defaults to use my Material theme, so that colours and fonts match without extra work.
19. As an application developer who uses Tailwind, I want to know where the defaults belong in the layer order, so that resets do not undo them and utilities still win.
20. As an application developer without Tailwind, I want generated markup not to assume it, so that I need no stand-in classes.
21. As an application developer, I want to choose the appearance of form fields once, so that generated and hand-written forms agree.
22. As an application developer, I want the page title and frame to follow the contract, so that the most visible part of every page is mine to style.
23. As an application developer, I want a list of every class in the contract, so that I do not have to read generated markup.
24. As an application developer, I want class names to be derived predictably from the Spec, so that I can write a rule before generating.
25. As a Maia developer, I want a test to fail when a class name changes, so that I do not break applications by accident.
26. As a Maia developer, I want a test to fail when a renderer emits a utility or an inline style, so that the contract does not erode.
27. As a user, I want Submit to stand out from Cancel, so that I do not press the wrong one.
28. As a user, I want a blotter to fit in the window, so that I do not scroll the page and the grid.
29. As a user, I want form fields to have a sensible width and spacing, so that forms are easy to read.
30. As a keyboard user, I want the tab order to match the visual order, so that I can follow the form.
31. As a user of Amy or the Showcase, I want screens to keep working as before, so that the change does not disrupt me.

## Implementation Decisions

**Class names**
- Every class starts with `maia-`, in kebab case. A variant is written `maia-<block>--<name>`, with the name derived from the Entity, form or field name in the Spec.
- There are three levels: component kind, Entity or form, and field.
- The vocabulary covers at least the following. The docs page is the full list.

| Area | Classes |
|---|---|
| Page | `maia-page`, `maia-page-title`, `maia-page-content`, `maia-page-actions` |
| Form | `maia-form`, `maia-form--<entity or form>`, `maia-form-fields`, `maia-form-field`, `maia-form-field--<field>`, `maia-form-error`, `maia-form-field-error`, `maia-form-actions`, `maia-submit-button`, `maia-cancel-button` |
| Dialog | `maia-dialog`, together with the form classes |
| Detail view | `maia-detail-view`, `maia-detail-view--<entity>`, `maia-detail-row`, `maia-detail-row--<field>`, `maia-detail-label`, `maia-detail-value` |
| Blotter | `maia-blotter`, `maia-blotter--<name>`, `maia-blotter-toolbar`, `maia-blotter-grid`, `maia-blotter-error` |
| Many-to-many | the existing `join-*` names with the `maia-` prefix |
| Loading | `maia-loading` |

- History and timeline blotters use the blotter classes.
- Blotters rendered as Material tables get classes for the table and for clickable rows, replacing their generated stylesheet.

**Generator**
- Renderers emit no Tailwind utilities, Bootstrap names, inline styles or component styles. The renderers of per-component stylesheets are removed, and components stop referring to those files.
- Each form field is rendered inside a wrapper with its field class. The date and time inputs of a timestamp share one wrapper.
- Generated select and typeahead components lose their own host style and get a host class instead.
- Read-only rows in edit forms use the detail row classes.
- Form fields lose their fixed appearance, and buttons lose the `color` attribute. Submit stays a filled button. Cancel becomes a plain one.
- The buttons of a detail page are rendered in one `maia-page-actions` container, which comes straight after the title in the markup, before the content. An application will usually show the buttons beside the title, and the tab order must agree with that.
- Detail rows are direct children of the element with `maia-detail-view`, so that an application can lay them out as a grid.
- Dialog width stays in TypeScript, because Material sets it there. The AG Grid theme is still supplied by the application.
- Field order comes from the Spec.

**`maia-ui`**
- The page layout, short id and chips cell renderer components follow the contract and lose their component styles.
- The package ships and exports the Default stylesheet, which an application includes with one Sass `@use`. All of its rules are in the cascade layer `maia`.
- It covers full-width fields, form spacing and maximum width, detail rows, action rows, page frame and blotter size. Colours and fonts come only from Material's system variables.
- By default, a blotter fills the height left below the page header, without making the page scroll.

**Applications**
- Showcase, Amy and Little Aircraft change together. There is no period in which old and new names are both emitted.
- Each regenerates its code, includes the Default stylesheet, and provides the outlined appearance through Material's default options.
- Each removes the global rules that the defaults replace. Amy's hand-written admin and project pages use `flex`, `ms-auto` and `page-content`, so those pages must move to the contract, or keep their rules, before the rules are deleted.
- Little Aircraft declares its layer order with `maia` after Tailwind's `base` and before `utilities`. The declaration is in a file of its own that is included first, because Sass puts the output of `@use` before a file's own rules, and a later declaration has no effect.

**Documentation**
- A docs page lists every class, how names are derived, how to include and override the defaults, the layer order for Tailwind, the form field provider, and what an application must do if it leaves the defaults out. AG Grid has no height of its own, so blotters need one.

## Testing Decisions

Good tests here check what an application can rely on: the class names, and that styles apply and can be overridden. They do not check exact spacing or colours, which are free to change.

- **Generated markup, as text.** The existing seam of the generator's UI renderer tests: build a small Spec, render, and assert on the source with literal class names. Cover forms, dialogs, detail views, pages, blotters and many-to-many controls. Also assert that the output has no inline styles, utilities, component styles or stylesheet references. Prior art: `AngularSignalFormConditionalPresenceTest`.
- **The Showcase in a browser.** The existing Playwright suite. Assert that:
  - the Default stylesheet applies to a generated form and detail view
  - an ordinary Showcase rule beats a default
  - a timestamp's two inputs share a wrapper
  - a blotter page does not scroll
- Showcase page objects that find elements by the old names move to the new ones. The existing suite then shows that behaviour is unchanged.
- Little Aircraft's black-box tests and Amy's tests must pass unchanged, except for selectors that use old names.

## Out of Scope

- Grouping fields into sections with headings.
- The jobs, props, toggles and elasticsearch dashboards (`dashboard-styling`).
- A new visual design for Little Aircraft (`ui-design`).
- Dark mode, though using theme variables keeps it possible.
- Screenshot comparison tests.

## Further Notes

- An application's own unlayered reset beats the Default stylesheet, for example by removing the space under an error message. Resets belong in a layer before `maia`.
- Angular Material's component styles are unlayered and beat the Default stylesheet. The defaults arrange Material controls and do not restyle their insides.
- Renaming a field in a Spec renames its class. Application CSS for the old name stops applying without an error.
- Little Aircraft uses the Maia UI libraries from the sibling checkout, so they must be rebuilt before its own build.

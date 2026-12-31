# Styling contract for the Maia dashboards

Status: ready-for-agent

Part 2 of 3. Depends on `ui-styling-contract`. Independent of `ui-design` in the mahana repo.

## Problem Statement

As an application developer, I cannot restyle the jobs, props, toggles and elasticsearch dashboards to match my application. Their styles are inside the components, where Angular's encapsulation makes them hard to override. Status colours are fixed in TypeScript, and not consistently: "running" is two different blues within the jobs dashboard.

## Solution

The dashboards follow the same **Styling contract** as generated UI (see `GLOSSARY.md` and ADR-0021). Each library supplies its own optional **Default stylesheet**, and status colours come from one shared set of variables. With the stylesheets included, the dashboards look as they do now, apart from the status colours becoming consistent.

## User Stories

1. As an application developer, I want the dashboards to carry `maia-*` classes, so that I can style them as I do generated screens.
2. As an application developer, I want dashboard class names to be specific to their library, so that they never clash with my own.
3. As an application developer, I want a stylesheet per library, so that I load only what I use.
4. As an application developer, I want my ordinary rules to beat the dashboard defaults, so that I never need `!important`.
5. As an application developer, I want to change a status colour in one place, so that every dashboard follows.
6. As an application developer, I want a status to be a class, so that I can change more than its colour.
7. As an application developer, I want the dashboards to use my Material theme, so that they belong to my application.
8. As an application developer, I want the docs to say that a dashboard needs its stylesheet, so that I am not surprised by a broken layout.
9. As an application developer, I want the docs to list the dashboard classes and status variables, so that I need not read the source.
10. As an operator, I want the same status to have the same colour everywhere, so that I can read a dashboard at a glance.
11. As an operator, I want the dashboards to look and work as before, so that the change does not disrupt me.
12. As a Maia developer, I want no colours in TypeScript, so that styling has one home.

## Implementation Decisions

- The generic class names in the four libraries, such as those for cards, headers and actions, become names prefixed with `maia-` and the subject of the library, e.g. `maia-job-card` and `maia-toggle-card`.
- Component stylesheets and inline styles move to one optional Default stylesheet per library. Each is exported from its package, included by the application with one Sass `@use`, and in the cascade layer `maia`.
- Components set a class for a status, e.g. `maia-status--failed`, and never a colour. The maps from status to colour in TypeScript are removed.
- `maia-ui` defines one shared set of status variables, e.g. `--maia-status-failed`, which the dashboard stylesheets use and an application can override.
- Where two colours are used for one status today, the implementer picks one and records it in the docs. Within the jobs dashboard, "running" has two blues, and "idle" is grey in one place and green in another.
- Other fixed colours give way to Material's system variables where a suitable one exists.
- Buttons lose the `color` attribute, which has no effect with Material 3 themes. A button that relied on it to signal danger gets a class instead.
- Chart sizes that are inline styles today move to the stylesheet.
- Every application that uses a dashboard includes that library's stylesheet in the same change. It is a clean break, with no old names kept.

## Testing Decisions

Good tests check that a status is shown and that behaviour is unchanged, not which shade is used.

- The existing Playwright tests of the props and toggles dashboards, in Showcase and Amy, show that behaviour is unchanged. Selectors that use old class names are updated.
- One Playwright assertion shows that an application rule or variable overrides a dashboard default.
- The existing unit tests of the libraries must pass. None was found that asserts on a colour.
- The jobs and elasticsearch dashboards are compared by eye before and after, because no browser tests that cover them were found.

## Out of Scope

- Redesigning the dashboards or changing what they show.
- Dark mode.
- Screenshot comparison tests.

## Further Notes

- A dashboard without its stylesheet looks broken, not merely plain. This is accepted, and the docs must say so.
- About 1,060 lines of component styles move, most of them in the jobs and toggles libraries.

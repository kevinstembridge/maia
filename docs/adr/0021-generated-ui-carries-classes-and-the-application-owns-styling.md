---
status: accepted
---

# Generated UI carries semantic classes, and the application owns the styling

Generated Angular components mixed Tailwind utilities, Bootstrap class names, inline styles and per-component stylesheets. An application could restyle some of it only by redefining utilities or fighting Angular's style encapsulation, and applications without Tailwind had to write stand-ins for its classes. From now on the Generator emits only semantic `maia-*` classes, for the kind of component, the Entity or form, and the field. These names are the **Styling contract** (see `GLOSSARY.md`). The application styles them from its global stylesheet.

So that a new application does not start with unstyled screens, `@maia/maia-ui` ships an optional **Default stylesheet**. Its rules are in the cascade layer `maia`, so any unlayered rule of the application wins, however specific the default is. The hand-written components in the Maia UI libraries follow the same contract.

## Considered Options

- **Component styles driven by CSS variables.** Screens would look right from the start, but an application could change only what Maia had made a variable, and layout does not reduce well to variables.
- **Utility classes supplied by the application to the Generator.** Suits Tailwind, but every change of style would need a regeneration.
- **Layout components supplied by the application.** Full control of the DOM, at the cost of a strict interface that each application must implement.
- **A starter stylesheet written once into each application.** The copies would drift apart and never receive fixes.

## Consequences

- Renaming a class is a breaking change. Tests pin the names, and the docs list them.
- Renaming a field or Entity in a Spec renames its class, and application CSS that targets the old name silently stops applying.
- An application can arrange fields in columns but cannot group them under a heading, because CSS cannot add elements. Field order comes from the Spec, so that the visual order and the tab order agree.
- An application that leaves out the Default stylesheet must size its blotters itself, because AG Grid has no height of its own.
- Angular Material's component styles are unlayered, so they beat the Default stylesheet. The inside of a Material control is styled through Material's theme variables.
- An unlayered reset in an application also beats the Default stylesheet, so resets belong in an earlier layer.
- An application that uses Tailwind must declare the order of the layers, with `maia` after `base` and before `utilities`.
- The appearance of form fields is the application's choice, made through Material's default options provider. AG Grid's theme is still supplied by the application in TypeScript.

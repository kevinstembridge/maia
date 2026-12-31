# Styling the UI

Generated components say what an element is and never how it looks. They carry class names that start with `maia-`,
the **Styling contract**, and the application styles those classes in its own global stylesheet. No regeneration is
needed to change the styling. See [ADR 0021](adr/0021-generated-ui-carries-classes-and-the-application-owns-styling.md)
for the reasoning.

Detail views and short ids follow the contract so far. The other generated components are being moved to it.


## Class names

A class that depends on a name in the Spec is written `maia-<block>--<name>`, with the name in kebab case. The field
`cruisingSpeedInKnots` becomes `maia-detail-row--cruising-speed-in-knots`. Renaming a field or an Entity therefore
renames its class, and CSS that uses the old name stops applying without an error.

| Class | Element |
|---|---|
| `maia-detail-view` | The host of every generated detail view |
| `maia-detail-view--<entity>` | The same element, for one Entity |
| `maia-detail-row` | A field of a detail view, or a read-only field of an edit form |
| `maia-detail-row--<field>` | The same element, for one field |
| `maia-detail-label` | The label in a detail row |
| `maia-detail-value` | The value in a detail row |
| `maia-loading` | What is shown while a detail view loads |
| `maia-short-id` | A shortened id with its copy button |
| `maia-short-id-text` | The text of a short id |
| `maia-short-id-copy` | The copy button of a short id |

Detail rows are direct children of the element with `maia-detail-view`, so the rows can be laid out as a grid:

```css
.maia-detail-view--model-series {
  display: grid;
  grid-template-columns: 1fr 1fr;
}
```


## The Default stylesheet

`@maia/maia-ui` has an optional stylesheet that gives these classes a basic appearance, with the colours of the
application's Material theme. Include it in the global stylesheet:

```scss
@use '@maia/maia-ui/styles/defaults';
```

An application that leaves it out starts with unstyled components.

All of its rules are in the cascade layer `maia`. Any ordinary, unlayered rule of the application overrides them,
however specific the selectors are, so `!important` is never needed.


## Resets, Tailwind and the order of layers

Two things can upset the defaults:

- **An unlayered reset beats them.** A rule such as `p { margin: 0 }` counts as an ordinary rule of the application.
  Put resets in a layer that comes before `maia`.
- **The order of layers is fixed by the first mention of each.** Declare it before anything else is included. Sass
  moves the output of `@use` above a file's own rules, so the declaration needs a file of its own.

With Tailwind, `maia` belongs after `base`, so that the reset does not undo the defaults, and before `utilities`, so
that utilities still win:

```scss
// _layers.scss
@layer theme, base, maia, components, utilities;
```

```scss
// styles.scss
@use './layers'; // must be first
@use './tailwind';
@use '@maia/maia-ui/styles/defaults';
```


## Angular Material

The component styles of Angular Material are unlayered, so they beat the Default stylesheet. Change the inside of a
Material control through the variables of its theme, not through the classes above.

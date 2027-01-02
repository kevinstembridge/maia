# Styling the UI

Generated components say what an element is and never how it looks. They carry class names that start with `maia-`,
the **Styling contract**, and the application styles those classes in its own global stylesheet. No regeneration is
needed to change the styling. See [ADR 0021](adr/0021-generated-ui-carries-classes-and-the-application-owns-styling.md)
for the reasoning.

Page frames, detail views, forms with their many-to-many controls, dialogs, blotters and short ids follow the contract. So do the dashboards of Maia's libraries: see
[Styling the dashboards](dashboard-styling.md).


## Class names

A class that depends on a name in the Spec is written `maia-<block>--<name>`, with the name in kebab case. The field
`cruisingSpeedInKnots` becomes `maia-detail-row--cruising-speed-in-knots`. Renaming a field or an Entity therefore
renames its class, and CSS that uses the old name stops applying without an error.

| Class | Element |
|---|---|
| `maia-page` | The frame of a page |
| `maia-page-title` | The title of a page |
| `maia-page-actions` | The container of the buttons of a page. It comes straight after the title |
| `maia-page-content` | Everything below the title and the buttons |
| `maia-detail-view` | The host of every generated detail view |
| `maia-detail-view--<entity>` | The same element, for one Entity |
| `maia-detail-row` | A field of a detail view, or a read-only field of an edit form |
| `maia-detail-row--<field>` | The same element, for one field |
| `maia-detail-label` | The label in a detail row |
| `maia-detail-value` | The value in a detail row |
| `maia-form` | The `<form>` element of every generated form |
| `maia-form--<entity or form>` | The same element, for the forms of one Entity, or for one standalone form |
| `maia-form-fields` | The container of the fields of a form |
| `maia-form-field` | The wrapper of one field. The date and time inputs of a timestamp share one |
| `maia-form-field--<field>` | The same element, for one field |
| `maia-select` | The host of a generated select |
| `maia-typeahead` | The host of a generated typeahead |
| `maia-form-field-error` | An error message of one field |
| `maia-join-entries` | The linked records of a many-to-many field with an effective range |
| `maia-join-entry` | One linked record |
| `maia-join-name` | The name of a linked record |
| `maia-join-remove-button` | The button that removes a linked record |
| `maia-join-effective-from-date`, `maia-join-effective-from-time` | The inputs for the start of a linked record's effective range |
| `maia-join-effective-to-date`, `maia-join-effective-to-time` | The inputs for the end of it |
| `maia-join-add-button` | The button that opens the form for linking a record |
| `maia-join-mini-form` | The form for linking a record |
| `maia-join-actions` | The container of the buttons of that form |
| `maia-join-confirm-button` | The button that links the record |
| `maia-join-cancel-button` | The button that closes that form |
| `maia-form-error` | An error message of the whole form or dialog |
| `maia-form-actions` | The container of the buttons of a form or dialog |
| `maia-submit-button` | The main button: it submits a form, or confirms a dialog |
| `maia-cancel-button` | The button that cancels a form or dialog |
| `maia-dialog` | The host of every generated dialog. A dialog with a form has the form classes too |
| `maia-dialog-message` | The question or statement of a dialog without a form |
| `maia-loading` | What is shown while a detail view, a form or a dialog loads |
| `maia-blotter` | The host of every generated blotter, including history and timeline blotters |
| `maia-blotter--<name>` | The same element, for one blotter. The history of an Entity is `maia-blotter--<entity>-history`, its timeline `maia-blotter--<entity>-timeline` |
| `maia-blotter-toolbar` | The container of the buttons above the rows |
| `maia-blotter-error` | The message that the rows could not be loaded |
| `maia-blotter-grid` | The AG Grid element |
| `maia-blotter-table` | The table of a blotter that is a Material table |
| `maia-blotter-clickable-row` | A row of that table that opens something when it is clicked |
| `maia-blotter-action` | An icon in a row of that table that does something when it is clicked |
| `maia-chips` | The container of the chips in a grid cell |
| `maia-chip` | One chip |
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

The title, the actions and the content are direct children of `maia-page`. By default the buttons are on a row below the
title. This puts them beside it:

```css
.maia-page {
  display: grid;
  grid-template-columns: 1fr auto;
}

.maia-page-content {
  grid-column: 1 / -1;
}
```

A hand-written page gets the same frame from `<maia-page-layout>`. Put its buttons in a direct child with the class
`maia-page-actions`.

The fields of a form are direct children of `maia-form-fields`, and can be laid out the same way. The read-only fields
of an edit form are detail rows in that container:

```css
.maia-form--city .maia-form-fields {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 1rem;
}

.maia-form--city .maia-form-field--name {
  grid-column: 1 / -1;
}
```

All the controls of a many-to-many field are in one `maia-form-field`, named after the field that refers to the other
Entity. The inputs inside it have wrappers too: `maia-form-field--entity`, `maia-form-field--effective-from`,
`maia-form-field--effective-to`, and one for each further field of the join.

By default a form is at most `36rem` wide. An application that wants a wide one sets `max-width` on `maia-form`.

Generated dialogs look like the forms on pages. A rule on `maia-dialog` applies to all of them:

```css
.maia-dialog {
  --mat-dialog-actions-alignment: start;
}
```

Material gives the host of a dialog `display: contents`, so it has no box of its own. Inherited properties and variables
set on it work, as do rules for the elements inside it, but a background, border or padding does not. Style the panel
around it through Material's theme. The width is set in TypeScript, where the dialog is opened.

### Blotters

By default, a blotter in a page frame fills the window below the header of the application, and only the rows scroll.
The header is taken to be `4rem` high. An application with another one says so:

```css
:root {
  --maia-app-header-height: 5.5rem;
}
```

The blotter must be a direct child of `<maia-page-layout>`. Anywhere else the grid is `70dvh` high, which an application
can change like any other default:

```css
.maia-blotter--aircraft .maia-blotter-grid {
  height: 25rem;
}
```

**Without the Default stylesheet, the application must give `maia-blotter-grid` a height and `display: block`.** AG Grid
has no height of its own, so its rows do not show without one.

The inside of the grid is styled with the AG Grid theme that the application supplies.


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

Generated form fields do not set an appearance. Choose one for the whole application, generated and hand-written fields
alike, with a provider in the application's configuration. Without it, Material's own default is the filled appearance:

```ts
{provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: {appearance: 'outline'}}
```

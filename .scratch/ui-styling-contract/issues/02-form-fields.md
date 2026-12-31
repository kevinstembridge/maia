# 02: Form fields and form actions follow the Styling contract

**What to build:** An application can lay out a generated form with CSS alone, such as two columns with one field across both, because every field sits in its own wrapper with its own class. The application chooses the appearance of form fields once. Submit stands out from Cancel. This covers create, edit and standalone forms, for both signal and reactive forms.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done. Field rendering is shared with dialogs, so fields inside dialogs change here too. The rest of the dialog is ticket 03.

**Blocked by:** 01: Detail views follow the Styling contract

**Status:** ready-for-agent

- [ ] Each form carries classes for the component kind and for its Entity or form name, and its fields sit in one container
- [ ] Each field sits in a wrapper with `maia-form-field` and a class for the field
- [ ] The date and time inputs of one timestamp share a wrapper
- [ ] Selects and typeaheads lay out like any other field, and have no component styles
- [ ] Errors at form and field level, the form actions, and the submit and cancel buttons carry contract classes, and the Bootstrap alert names are gone from forms
- [ ] No appearance is fixed on a form field, and generated form buttons have no `color` attribute
- [ ] Submit is a filled button and Cancel is a plain one
- [ ] All three apps provide the outlined appearance through Material's default options. Hand-written fields that relied on Material's own default are checked, and set explicitly where they should not change
- [ ] Generated create, edit and standalone forms have no stylesheets, and their stylesheet renderers are gone
- [ ] The Default stylesheet gives forms full-width fields, spacing, a maximum width and an action row, and the apps drop the global rules it replaces
- [ ] Renderer tests pin the class names for signal and reactive forms
- [ ] A Showcase browser test shows that a timestamp's two inputs share a wrapper and that a default applies to a form
- [ ] Showcase page objects that used the old error class use the new one
- [ ] The docs page lists the classes added here, and explains the form field provider
- [ ] Showcase, Amy and Little Aircraft are regenerated, and their tests pass

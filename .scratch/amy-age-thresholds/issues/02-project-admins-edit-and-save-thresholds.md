# 02: Project admins edit and save thresholds

**What to build:** A project admin edits the dialog's matrix and saves it, so the project's Age thresholds are stored. Viewers see the same matrix read-only. Saving sends the whole matrix; the server validates it and replaces the project's rows in one transaction, dropping rows for columns that no longer exist. Validation is enforced in both the dialog and the server: each value a whole number of at least 1, strictly increasing within a column (Warning < Overdue < Critical), and no blanks. Saving never touches Jira.

**Blocked by:** 01 (Read-only Age thresholds with defaults)

**Status:** ready-for-agent

- [ ] `PUT` on the project's `age-thresholds` resource takes the whole matrix, requires `AMY_PROJECT_ADMIN`, and replaces the project's rows in one transaction
- [ ] The server refuses non-integer values, values below 1, values not strictly increasing within a column, and blanks, with a clear error
- [ ] The server refuses `PUT` from a project viewer and from a user with no access, and stores nothing
- [ ] Rows for columns that are no longer plotted are dropped on save
- [ ] A saved row wins over the defaults, even when equal to them
- [ ] For admins, the dialog's cells are editable, with Save, Cancel and Reset to defaults
- [ ] Invalid cells show an inline error, and Save is disabled until the whole matrix is valid
- [ ] Cancel discards edits; Reset to defaults refills 5, 10 and 15 without saving
- [ ] For viewers, the cells are disabled and only Close is offered
- [ ] Saving does not trigger a Jira call
- [ ] Black box tests cover every validation rule, the refusals, replacing and dropping rows, and no Jira refetch
- [ ] Playwright tests cover editing and saving, inline errors, Cancel, Reset to defaults, and the read-only view for a viewer

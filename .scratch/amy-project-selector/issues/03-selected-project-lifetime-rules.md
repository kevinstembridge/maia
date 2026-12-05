# 03: Selected project lifetime rules

**What to build:** The Selected project stays selected on pages that belong to no project (the Projects page, project creation, admin pages, properties, toggles): the selector keeps showing its name and "Project settings" stays available. It changes only when another project is chosen or opened. Signing out clears the selection and the project list, so the next user starts with "Select project". If the selected project is no longer in the user's reloaded list (for example, access was removed), the selection is cleared. Nothing is persisted across browser reloads except what the URL itself supplies.

**Blocked by:** 01.

**Status:** resolved

- [ ] After selecting a project, navigating to `/projects` and an admin page keeps the name in the trigger
- [ ] Signing out then signing in as another user shows "Select project" and only that user's projects
- [ ] A selected project that drops out of the reloaded list is cleared and the trigger shows the hint
- [ ] A reload on a non-project page shows the hint, with nothing stored in local storage
- [ ] Cases added to `ProjectSelectorPlaywrightTest`
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

# 01: Project selector shows and switches the selected project

**What to build:** A signed-in user sees a Project selector in the Amy site header, right after the "Amy" title, on every page. With no Selected project it reads "Select project" with an `edit` icon; once a project is selected it shows that project's name, with the same icon. Opening any page of an Amy project (deep link, reload, back button) makes it the Selected project. Clicking the selector lists the user's Amy projects sorted by name (scrollable, no search), with the Selected project marked; choosing one navigates to that project's dashboard. An app-wide SignalStore (`@ngrx/signals`) holds the project list and the selected project id and is the single source of truth. The list loads on sign-in. The main menu's "Project settings" item reads from this store instead of the separate project fetch in the app root. The Projects page, the main menu's "Projects" item and the one-project auto-redirect stay unchanged. Nothing is persisted between visits. Use the glossary terms **Selected project** and **Project selector**.

**Blocked by:** None (can start immediately).

**Status:** resolved

- [ ] A new `ProjectSelectorPlaywrightTest` (beside the existing project Playwright tests) drives the real UI and backend
- [ ] The selector is visible after the title on every page when signed in, and absent on the login page
- [ ] With no project open, the trigger reads "Select project" with the `edit` icon
- [ ] Deep-linking to a project's dashboard or settings page selects it and the trigger shows its name
- [ ] The dropdown lists the user's projects (a system admin sees all) sorted by name, with the selected one marked
- [ ] Choosing a project navigates to its dashboard, including from the project's settings page and from an admin page
- [ ] "Project settings" in the main menu still appears only when the user can administer the selected project, now driven by the store
- [ ] The Projects page and one-project auto-redirect behave as before
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

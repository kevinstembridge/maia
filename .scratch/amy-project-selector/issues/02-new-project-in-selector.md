# 02: "New project..." in the Project selector

**What to build:** The Project selector's dropdown ends, after a divider, with a "New project..." choice that goes to the project creation page. Every signed-in user sees it; the server remains the authority on whether creation is allowed. When the user has no projects, the dropdown shows a disabled "No projects" line above the divider, and "New project..." still works. After a project is created, the store reloads the project list and the new project becomes the Selected project through the normal navigation to its dashboard, with no special case, so the selector shows its name straight away.

**Blocked by:** 01.

**Status:** resolved

- [ ] "New project..." is the last item, below a divider, and navigates to the project creation page
- [ ] A user with no projects sees a disabled "No projects" line and a working "New project..."
- [ ] Creating a project makes it appear in the dropdown without a page reload and shows as the selected project
- [ ] Cases added to `ProjectSelectorPlaywrightTest`
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

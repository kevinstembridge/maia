# 03: amy Angular shell with login

**What to build:** A system admin opens amy in a browser, signs in on the login page, and lands on an empty Projects page inside the app shell. The ui module follows the showcase UI: the committed `maia-libs` symlink to the shared UI workspace (the arrangement that avoids the duplicate-Angular NG0203 problem), the generated auth store, guard and service, a main menu with Projects, and a user menu with the current user, sign out and "My permissions". The built bundle is served by the Spring Boot app as static resources and the app's resource processing depends on the Angular build. A Playwright journey signs in and out as the seeded system admin.

**Blocked by:** 02 (User entity, login and seeded system admin)

**Status:** ready-for-agent

- [ ] The Angular app builds as part of the Gradle build and is served by the Spring Boot app
- [ ] Opening any page while signed out redirects to the login page, and signing in returns the user to the page they asked for
- [ ] A wrong password shows a clear message on the login page
- [ ] After sign-in the shell shows the Projects menu item, an empty Projects page, and a user menu with the current user, "My permissions" and sign out
- [ ] Sign out returns to the login page and protected pages are refused again
- [ ] A Playwright journey covers sign-in, the shell, and sign-out, using the existing Playwright base class and a page object for the login page
- [ ] The committed `maia-libs` symlink is in place and the dev server and production build both resolve the shared libraries

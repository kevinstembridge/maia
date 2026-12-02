# 01: amy modules and build wiring, booting against its own Postgres

**What to build:** A new `amy` application exists in the repo and starts. It has the eight modules of the showcase split (spec, domain, dao, repo, service, web, app, ui), each included in the Gradle build, with `AppKey("amy")` and its own application spec, a generation task per generated module (the showcase's hand-rolled pattern, not the unproven Gradle plugin), its own compose file with a Postgres port that does not clash with the showcase's, and no jobs, Hazelcast or Elasticsearch modules. The Spring Boot app boots against Postgres and answers a health request. This ticket also pins down how the generator's table-creation SQL reaches Flyway migrations, and the database and role names, and records both in the amy spec. No entities yet beyond what is needed to boot.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The amy modules are included in the build, and the full build command (`./gradlew clean build -Dplaywright.headless=true`) passes with them
- [ ] A generation task per generated module regenerates code from amy's application spec, and `clean` removes the generated output
- [ ] amy's compose file starts its own Postgres on a port other than the showcase's 5433, and the app connects to it with Flyway running
- [ ] A black-box test boots the app against a Testcontainers Postgres and gets a successful health response
- [ ] The way generated table-creation SQL becomes a Flyway migration is written down in the amy spec
- [ ] The showcase still builds and its tests still pass

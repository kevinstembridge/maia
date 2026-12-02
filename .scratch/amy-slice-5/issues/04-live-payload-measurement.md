# 04: Payload measurement against a real Jira project

**What to build:** A payload measurement that can run against a real large Jira project, so the load budget (under 30 seconds and under 5 MB compressed for 5,000 issues) is shown by evidence instead of assumed. It runs the same chart-data path as the existing generated-site measurement, pointed at a real site and project configured through the environment (`AMY_JIRA_BASE_URL`, `AMY_JIRA_EMAIL`, `AMY_JIRA_TOKEN`, the project key and optionally a board). It runs only when explicitly asked for with the same switch the live Jira smoke test uses, never in the default build, and never touches Jira otherwise. It records only numbers to a file under the build output: the number of issues, raw and compressed bytes, cold and warm backend time, the number of Jira calls, and whether each budget was met; it never records issue titles, project names or any other Jira content, so the result can be committed.

An automated implementer cannot run it against a real Jira. They write it so the same code path also runs against the fake Jira in the build's own tests (so it stays working), and document the command a person runs with their own credentials. The design is updated: the payload section says where the real result will be recorded and the open item "real payload size on a large project" points to the command; the design's mention of the Jira token's environment variable name is corrected to `AMY_JIRA_TOKEN`. When a person later runs it for real, they add the numbers to the design.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] A live measurement exists, excluded from the default build and run only with the live switch and the Jira environment variables set; with them unset it does nothing and fails nothing
- [ ] It records issue count, raw and compressed bytes, cold and warm backend time, Jira call count and whether each budget was met, as numbers only, to a file under the build output
- [ ] Nothing recorded or logged contains issue titles, project names, the token or the email address
- [ ] The same measurement code runs against the fake Jira in the build's own tests, asserting the recorded numbers are present and consistent with the data served (not their values)
- [ ] The design documents the command to run it for real, notes that the result is to be added there, and names the token's environment variable `AMY_JIRA_TOKEN`
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

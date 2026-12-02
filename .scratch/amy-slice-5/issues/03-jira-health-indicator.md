# 03: Jira health indicator

**What to build:** amy's health endpoint reports whether amy can reach Jira and sign in. A new health indicator makes one cheap authenticated call to Jira that identifies the signed-in account, using the existing client's credentials, with no retries and a timeout of a few seconds, and caches its result for about a minute. It reports UP when Jira answers, and DOWN with a reason otherwise: "credentials rejected" for a 401 or 403 (the existing credential error) and "unreachable or erroring" for anything else (timeouts, connection failures, 5xx, 429). The reason never includes the Jira API token, the account's email address or any Jira response body. An anonymous probe sees only the overall status; a signed-in system admin sees the Jira component and its reason. The Jira indicator is part of the overall health but not of the liveness and readiness groups, so a Jira outage never restarts amy or removes it from service. The health endpoint stays open to anyone as it is today, and the dashboard's existing "amy can't sign in to Jira" handling is unchanged.

The fake Jira gains the account-identity call, checking the same Basic credentials as the others, and can be scripted to answer 401, to answer 500 and to hang, so every state can be tested over real HTTP.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The health endpoint includes a Jira component that is UP when Jira answers the identity call and DOWN otherwise, with the two distinct reasons
- [ ] The probe makes one call, no retries, times out after a few seconds, and is cached for about a minute (a second probe inside the minute makes no Jira call)
- [ ] An anonymous caller sees only the overall status; a signed-in system admin sees the Jira detail; no secret, email address or response body appears in either
- [ ] Liveness and readiness stay UP when Jira is down; the overall health is DOWN
- [ ] The fake Jira answers the identity call with credential checking and can be scripted to answer 401, answer 500 and hang
- [ ] Black-box tests cover Jira answering, 401, 500, hanging and unreachable, for an anonymous caller and a system admin, and the cache; existing dashboard tests that rely on the credential error are unchanged and pass
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes

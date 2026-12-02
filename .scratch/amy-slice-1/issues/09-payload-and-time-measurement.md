# 09: Payload and time measurement

**What to build:** The team learns early whether pulling a whole project on every first load and refresh is fast and small enough. A generator produces a fake-Jira fixture of 5,000 issues with realistic status histories. The chart-data endpoint is run against it, the serialized response size (compressed) and the backend time to produce it are measured, and the results are recorded in the amy spec next to the budget: a first load under 30 seconds and a payload under 5 MB compressed for 5,000 issues. If either is exceeded, the ticket records that and raises the decision on incremental refresh or paging as a new question, without changing the design itself.

**Blocked by:** 07 (Chart data for an Amy project)

**Status:** ready-for-agent

- [ ] A repeatable generator produces the 5,000-issue fixture with realistic histories (several column changes per issue, a mix of open and finished issues)
- [ ] A test or task runs the chart-data endpoint against it and reports compressed payload size and backend time
- [ ] The measured numbers and the pass or fail against the budget are written into the amy spec
- [ ] If the budget is exceeded, a follow-up question about incremental refresh or paging is recorded, not implemented
- [ ] The measurement is not part of the default build's pass/fail unless the team decides otherwise, so ordinary builds stay fast

# 08: Batch use with alternative lookups

**What to build:** Prove and document the limitation that started this work: one generated Entity validator can be used with different repository behaviour depending on whether it runs for REST or in a batch Job. Show the same `ValidationSample` validator constructed once with the repo-backed lookups and once with a caching batch lookup, and show a batch caller that validates many rows, collects each row's result and carries on past failures without ever seeing an exception.

**Blocked by:** 05, 06

**Status:** ready-for-agent

- [ ] The same generated validator class is constructed with two different lookup implementations and gives the right answer through each
- [ ] A caching lookup avoids repeating a foreign key query for repeated reference values across many rows
- [ ] A batch-style caller validates a mix of valid and invalid rows, records every row's result, and does not stop at the first failure
- [ ] The batch path produces the same Violations as the REST path for the same data
- [ ] A short note (in the framework's existing documentation) explains how a Job wires its own lookups

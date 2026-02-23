---
id: TASK-1
title: Fix ServiceLoader dual-locking synchronization strategy
status: To Do
assignee: []
created_date: '2026-02-23 22:39'
labels:
  - thread-safety
dependencies: []
references:
  - src/main/java/org/jboss/ws/api/util/ServiceLoader.java
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
ServiceLoader in `org.jboss.ws.api.util` uses a `WeakHashMap` wrapped in `Collections.synchronizedMap` (line 57), but then also performs manual `synchronized` blocks on the same map (lines 156–162). This creates redundant locking overhead and a confusing concurrency contract.

Pick one consistent synchronization strategy:
- Option A: Remove the `Collections.synchronizedMap` wrapper and rely solely on explicit `synchronized` blocks (preferred if fine-grained locking is needed).
- Option B: Keep `synchronizedMap` and remove the manual `synchronized` blocks (only if all accesses are single-operation and don't need compound atomicity).

The current code requires compound atomicity (check-then-put), so Option A is likely the correct choice.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 ServiceLoader uses exactly one synchronization strategy (no redundant locking)
- [ ] #2 Compound operations (check-then-put on the serviceMap cache) remain atomic
- [ ] #3 Existing ServiceLoader behavior is preserved (service lookup, caching, classloader-scoped maps)
- [ ] #4 Project builds cleanly with `mvn clean install`
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 A new test is added to verify the task changes are effective and avoid future regressions
- [ ] #2 Tests pass
- [ ] #3 No regression is introduced
<!-- DOD:END -->

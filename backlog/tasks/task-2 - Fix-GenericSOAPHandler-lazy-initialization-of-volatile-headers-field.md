---
id: TASK-2
title: Fix GenericSOAPHandler lazy initialization of volatile headers field
status: To Do
assignee: []
created_date: '2026-02-23 22:39'
labels:
  - thread-safety
dependencies: []
references:
  - src/main/java/org/jboss/ws/api/handler/GenericSOAPHandler.java
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In `GenericSOAPHandler` (`org.jboss.ws.api.handler`), the `headers` field is declared `volatile` (line 39) and checked for null in `getHeaders()` (lines 48–52), but there is no synchronization guarding the lazy initialization. If `setHeaders()` is called from one thread while another calls `getHeaders()`, the caller may see a stale null and return `Collections.emptySet()` even though headers were just set.

The fix should either:
- Initialize `headers` eagerly in the constructor (simplest, since there's no expensive computation), or
- Use proper double-checked locking if lazy initialization is truly needed.

Given that `headers` is just a `Set<QName>` with no expensive setup, eager initialization to `Collections.emptySet()` and replacing null checks is the cleanest approach.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The `headers` field has a well-defined initialization strategy (no race between getHeaders/setHeaders)
- [ ] #2 getHeaders() never returns an inconsistent result under concurrent access
- [ ] #3 Existing handler behavior (setting and retrieving SOAP headers) is preserved
- [ ] #4 Project builds cleanly with `mvn clean install`
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 A new test is added to verify the task changes are effective and avoid future regressions
- [ ] #2 Tests pass
- [ ] #3 No regression is introduced
<!-- DOD:END -->

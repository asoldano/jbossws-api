---
id: TASK-3
title: Fix GenericHandler volatile handlerName field threading contract
status: To Do
assignee: []
created_date: '2026-02-23 22:39'
labels:
  - thread-safety
dependencies: []
references:
  - src/main/java/org/jboss/ws/api/handler/GenericHandler.java
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In `GenericHandler` (`org.jboss.ws.api.handler`), the `handlerName` field is declared `volatile` (line 35) but `getHandlerName()` and `setHandlerName()` have no synchronization. While `volatile` guarantees visibility, the current pattern suggests the author may have intended stronger guarantees (e.g., atomic read-modify-write), or `volatile` may be unnecessary if the field is only written once during initialization.

Clarify the threading contract:
- If `handlerName` is set once during initialization and then only read, document this with a comment and keep `volatile` (or make the field final if the value is always known at construction time).
- If `handlerName` can change at runtime, ensure the getter/setter pair provides the intended atomicity guarantees, or document the expected usage pattern.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The threading contract for `handlerName` is explicit (via code structure, comments, or both)
- [ ] #2 If the field is effectively write-once, it is either final or documented as such
- [ ] #3 If the field is mutable, concurrent get/set access is safe
- [ ] #4 Project builds cleanly with `mvn clean install`
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 A new test is added to verify the task changes are effective and avoid future regressions
- [ ] #2 Tests pass
- [ ] #3 No regression is introduced
<!-- DOD:END -->

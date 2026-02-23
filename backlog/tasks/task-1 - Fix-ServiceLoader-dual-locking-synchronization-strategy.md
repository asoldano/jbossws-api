---
id: TASK-1
title: Fix ServiceLoader dual-locking synchronization strategy
status: Done
assignee: []
created_date: '2026-02-23 22:39'
updated_date: '2026-02-23 23:49'
labels:
  - thread-safety
dependencies: []
references:
  - src/main/java/org/jboss/ws/api/util/ServiceLoader.java
priority: medium
ordinal: 1000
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
- [x] #1 ServiceLoader uses exactly one synchronization strategy (no redundant locking)
- [x] #2 Compound operations (check-then-put on the serviceMap cache) remain atomic
- [x] #3 Existing ServiceLoader behavior is preserved (service lookup, caching, classloader-scoped maps)
- [x] #4 Project builds cleanly with `mvn clean install`
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
## Implementation Plan

### Root Cause Analysis

The dual-locking pattern is an artifact of incremental evolution, not intentional design:

1. **Original code** (pre-2016): Used `Collections.synchronizedMap` as the sole synchronization mechanism. The `getServiceNameUsingCache` method accessed the map without explicit `synchronized` blocks. This was **insufficient** — the method does a compound check-then-put on the outer map (get the inner map; if null, create and put it), which is not atomic with `synchronizedMap` alone.

2. **JBWS-4027 fix** (Nov 2016, Richard Opalka): Correctly identified the race condition and added `synchronized (serviceMap) { ... }` around the compound operation. However, the `Collections.synchronizedMap` wrapper was not removed — likely an oversight during the refactoring, not an intentional design choice.

3. **Result**: Today, the `synchronizedMap` wrapper adds a redundant second layer of locking on every `get()` and `put()` call inside the `synchronized` block, where the outer lock is already held.

### Chosen Approach: Option A — Remove `synchronizedMap`, keep explicit `synchronized`

**Why Option A is correct:**
- The compound check-then-put in `getServiceNameUsingCache` (lines 156–162) requires atomicity that only explicit `synchronized` blocks provide. `synchronizedMap` cannot provide compound atomicity.
- `getServiceNameUsingCache` is the **only** method that accesses `serviceMap` — there are no other access points to protect.
- The `synchronized (serviceMap)` block locks on the object referenced by the `serviceMap` field. Changing the field value from a `SynchronizedMap` wrapper to a raw `WeakHashMap` simply changes which object is the lock monitor. Since the field is assigned exactly once (static initializer) and read consistently, the lock semantics are preserved.

**Why Option B is wrong:**
- Removing the `synchronized` block while keeping `synchronizedMap` would reintroduce the original race condition: two threads could both `get()` null from the outer map and both `put()` new inner maps, with one overwriting the other and losing cached entries.

### API / Compatibility Impact

- **None.** The `serviceMap` field is `private static` in a `final` class. No external code can reference it.
- Callers (`MAPBuilderFactory`, `WSContractConsumer`, `WSContractProvider`, `ClientConfigUtil`) all use the public `loadService()` API, which is unchanged.
- Binary and behavioral compatibility are fully preserved.

### Note on the Benign Race in Inner Map Access

Lines 163–174 perform a check-then-put on the inner `ConcurrentHashMap` **outside** the `synchronized` block. This is a deliberate design choice:
- Two threads with the same classloader could both miss the cache and both read the same service file.
- This is **benign**: both read the same value, and `ConcurrentHashMap.put()` is atomic. The last writer wins but writes an identical value.
- The alternative (holding the outer lock during file I/O) would be worse — it would serialize all service loading across all classloaders.

**This benign race should be left as-is** — it's a valid concurrency tradeoff and not part of this task's scope.

### Implementation Steps

#### Step 1: Modify `ServiceLoader.java`

**Change the `serviceMap` field declaration** (line 57):
```java
// Before:
private static Map<ClassLoader, Map<String, String>> serviceMap = Collections.synchronizedMap(new WeakHashMap<ClassLoader, Map<String, String>>());

// After:
private static final Map<ClassLoader, Map<String, String>> serviceMap = new WeakHashMap<>();
```

Two changes in one:
1. Remove `Collections.synchronizedMap()` wrapper — it's redundant with the explicit `synchronized` block.
2. Add `final` — the field is assigned once and should never be reassigned. This makes the threading contract explicit: the lock monitor object (`serviceMap`) cannot change.

**Remove the now-unused `Collections` import** (line 29):
```java
// Remove: import java.util.Collections;
```

No other code in `ServiceLoader.java` uses `Collections`.

#### Step 2: Add test infrastructure

The project currently has **no test directory at all**. We need to:

1. Add JUnit 4 as a test dependency in `pom.xml` (JUnit 4 is standard for JBoss projects of this era, and avoids introducing JUnit 5 platform dependencies).
2. Create `src/test/java/org/jboss/ws/api/util/` directory.

#### Step 3: Write `ServiceLoaderTest.java`

Test cases:
1. **Service loading via META-INF/services** — place a test service file in `src/test/resources/META-INF/services/`, verify `loadService` resolves and instantiates the implementation.
2. **Caching behavior** — call `loadService` twice with the same classloader and property name, verify the same class is resolved (indirectly confirms the cache works).
3. **Fallback to default factory** — call `loadService` with a property name that has no META-INF/services file and no system property, verify it falls back to the provided default factory class name.
4. **Concurrent access** — launch multiple threads calling `loadService` concurrently with the same and different classloaders, verify no exceptions and correct results. This validates that the single-locking strategy is sufficient.

#### Step 4: Verify

Run `mvn clean install` to confirm build + tests pass.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Changes Made

### `ServiceLoader.java`
- Removed `Collections.synchronizedMap()` wrapper from `serviceMap` field — redundant with the explicit `synchronized (serviceMap)` block in `getServiceNameUsingCache()`
- Added `final` modifier to `serviceMap` to make the threading contract explicit (lock monitor cannot change)
- Removed unused `java.util.Collections` import
- Updated Javadoc comment on the field to accurately describe the synchronization strategy

### `pom.xml`
- Added JUnit 4.13.2 test dependency (test scope)

### New test files
- `src/test/java/org/jboss/ws/api/util/TestService.java` — test service class
- `src/test/java/org/jboss/ws/api/util/DefaultTestService.java` — default fallback service class
- `src/test/resources/META-INF/services/org.jboss.ws.api.util.TestService` — service descriptor
- `src/test/java/org/jboss/ws/api/util/ServiceLoaderTest.java` — 4 test cases covering META-INF/services loading, default fallback, caching, and concurrent access (16 threads)
<!-- SECTION:NOTES:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 A new test is added to verify the task changes are effective and avoid future regressions
- [x] #2 Tests pass
- [x] #3 No regression is introduced
<!-- DOD:END -->

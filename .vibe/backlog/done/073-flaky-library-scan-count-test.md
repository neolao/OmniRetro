---
status: done
---
# Flaky Library Scan Count Test

## Description
The unit test `requests merged into a running scan end with one more count` (`LibraryTest`) failed once in a full run on 2026-12-09 with `expected:<1> but was:<0>` on `completedScans`, then passed 3 times alone and in the next full run. A flaky test hides real failures and blocks the Definition of Done at random.

## Acceptance Criteria
- [x] The cause of the failure is reproduced (for example by running the test in a loop) and named: test timing or a real race in the library scan
- [x] If it is a real race, `awaitIdle` returning means the completed scan count is already published, proven by a test that fails before the fix
- [x] The test passes 200 runs in a row

## Notes
Observed during item 070 (no library code touched). Cause (2026-12-09): a real race in the library — the end of a scan was published in two state updates (`scanning = false` first, `completedScans + 1` second), so `awaitIdle` could return between them with the old count. Fixed by one update for the whole end of scan, also when the final publish fails. Proof: `ends a scan once, with its count` and `ends two scans in a row with counts one and two` fail on the previous code (31 tests, 2 failed) and pass with the fix; 200 runs each of the originally flaky test and of the two-scans test in one JVM (JUnitCore loop, temporary test removed): 400 runs, 0 failures; full suite 1436 tests, 0 failures.

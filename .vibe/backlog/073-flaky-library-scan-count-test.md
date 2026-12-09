---
status: todo
---
# Flaky Library Scan Count Test

## Description
The unit test `requests merged into a running scan end with one more count` (`LibraryTest`) failed once in a full run on 2026-12-09 with `expected:<1> but was:<0>` on `completedScans`, then passed 3 times alone and in the next full run. A flaky test hides real failures and blocks the Definition of Done at random.

## Acceptance Criteria
- [ ] The cause of the failure is reproduced (for example by running the test in a loop) and named: test timing or a real race in the library scan
- [ ] If it is a real race, `awaitIdle` returning means the completed scan count is already published, proven by a test that fails before the fix
- [ ] The test passes 200 runs in a row

## Notes
Observed during item 070 (no library code touched). The assertion at `LibraryTest.kt:148` reads `library.state.value.completedScans` right after `library.awaitIdle()`: the count may be published after the scan is marked idle (not verified).

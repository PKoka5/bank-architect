# Bank Architect PR review, 30 December 2026

Review of six contributions by michaelcmelton against published main
`adb973f22fbd7a4611673c898b5ac067a0cc6194`. All 37 changed files in the
isolated builds matched the GitHub blobs after line-ending normalization.
The results below apply to these revisions only.

| PR | Reviewed head | Recommendation |
| --- | --- | --- |
| [#72](https://github.com/PKoka5/bank-architect/pull/72) | `6c343817b28d8252592f3cbfe97a60cb8b741d24` | Hold for simulation review and cape ranking |
| [#68](https://github.com/PKoka5/bank-architect/pull/68) | `d6dc972fb23d27399a5dd402f9ced6483d369002` | Fix progress with highlights disabled |
| [#71](https://github.com/PKoka5/bank-architect/pull/71) | `6b26c8751c0e2a73f0f81e68b336d09638ab0b0e` | Confirm how moved categories should retain item order |
| [#70](https://github.com/PKoka5/bank-architect/pull/70) | `45beaa2cf6d12a210517bda28fabf939fccff4ec` | Reconcile with the local editor work |
| [#69](https://github.com/PKoka5/bank-architect/pull/69) | `92dd1ef563f4d53f573b06bde4cda3ef318aeec5` | Accept the Main preference fix on its own merits |
| [#67](https://github.com/PKoka5/bank-architect/pull/67) | `74baa8e15e6bcea98bd961439c48751443fffbe7` | Defer the optional feature until the guide lifecycle is covered |

## Findings

### #72 — Build failure and a missing tie-break

All 2,619 JUnit tests and all 1,950 simulation scenarios completed. Gradle
failed at `verifySimulationBaselines`. The registry adds five IDs and the
benchmark moves to protocol 3, while `build.gradle` retains the protocol 2
expectations. Comparing all four reports with the build's CRLF normalization
confirmed that each differs. The first mismatch was `report.tsv`, expected
`508b2d96…`, actual `8eb3ce70…`. Review the changed sample and behavior
before approving any new fingerprints. The local three-ID baseline also
uses protocol 3 and cannot be assumed to fit the five-ID registry.

The submitted test compares working capes against regular Saradomin cape
2412. Running the local `EndgameCombatPlacementTest` from `10fc3e4` against
the PR instead exposed two failures. Main and Ironman both selected Imbued
saradomin cape 21791 ahead of Imbued ancient cape 34633 at equal stats.
Putting only the local `gear-tier-catalog.tsv` first on the test classpath
changed the result from 28/30 to 30/30. The only extra row is tier 5 for
34633. Retain the equal-stat regression alongside the PR's variant coverage,
including the Max cape and broken forms. Verify generated data separately.

### #68 — Recovery still reads zero without next-move highlights

In `BankGuideOverlay.java` lines 178–189, disabling **Show next manual move**
selects the stateless assessment. The PR carries the starting total only
in `TabRouteAdvisor.Session.pin`. Both paths still display progress.

Replayed the PR's transfer with Main [9], tab 1 [1], tab 2 [2, 3, 4].
The bank changed from [1, 2, 3, 4, 9] with tab sizes [3, 1] to
[1, 3, 4, 2, 9] with sizes [2, 2].

| Path | Before | After |
| --- | --- | --- |
| Session with advice enabled | 0/2 | 1/2 (50%) |
| Stateless assessment with advice disabled | 0/2 | 0/1 (0%) |

Track recovery progress on both paths while preserving the player's ability
to move freely with highlights off. Cover toggling the setting during recovery.
The separate comment on [#65](https://github.com/PKoka5/bank-architect/issues/65)
about redundant work before a collapse concerns routing and remains open.

### #71 — Destinations follow category moves, saved sequences stay behind

The new tests cover a merge, moving an empty tab, restarting and moving
into Main. `BlueprintItemOrders.followMovedTags` updates captured destinations
only. This fixes the split reported in [#56](https://github.com/PKoka5/bank-architect/issues/56)
for new moves. Existing mismatches are left alone.

Replayed a snapshot with Food [385, 333] in tab 5 and Gear [4151] in tab 7.
After moving Food to tab 7, all three routes pointed at 7. The serialized
sequences still read `5:385,333|7:4151`. Given the automatic order
[4151, 333, 385], the resulting tab was [4151, 333, 385]. The saved Food
order no longer controlled the two items. Decide whether to append moved
items in their saved relative order or document automatic ordering on arrival.
Include a return move and an absent item in the regression case.

### #70 — Preserve the dialog's original context

Both implementations offer **Order only** and **Order and moved items**.
The PR captures the preview and editing context before displaying the modal
dialog. The local draft reads both after the choice, so a refresh while the
dialog is open could apply the choice to a different preview. Keep the
pre-dialog values and reject a stale save. Preserve the local editor changes
for [#52](https://github.com/PKoka5/bank-architect/issues/52).

The PR also distinguishes an explicit sequence from saved destinations in
the status label. Ensure full reset remains available after clearing only the
sequence, including when a routed item is absent. The submitted model tests
exercise successive resets. The modal interaction still needs a client check.

### #69 — Main preference fixed, original report needs confirmation

The PR removes the forced family order in both profile reading and preview
construction. Main defaults to **By family** and explicit **Grab area** survives
a profile switch and restart. The four-row fixture exercises eight complete
families. The reporter in [#62](https://github.com/PKoka5/bank-architect/issues/62)
described four-dose items separating after row three without identifying
the preset or saved order. Confirm those details before closing the issue.
An existing manual sequence can still take priority. Update the Main potion
description in the README when integrating.

### #67 — Keep guidance manual and avoid invalidating editor drafts

The recommendation is off by default. It counts the mode switch, breaks
ties by preference, and asks the player to switch manually. The new tests
exercise the arithmetic. The overlay fixture only covers Auto disabled.

The new keys `autoRearrange` and `preferredRearrangeMode` fall through
`IronmanBankArchitectPlugin.onConfigChanged` to `refreshSettings`. That
increments `settingsRevision`, which is part of the editor's saved context.
Changing guidance can therefore make a draft stale and trigger bank analysis.
Treat these as display settings like `suggestNextMove`. Check an active
draft and an enabled overlay through prompt, manual mode change and resumed
guidance with no drag counted. The mode read also maps every nonzero value
to Insert. Guard unsupported values before recommending a switch as requested
in [#66](https://github.com/PKoka5/bank-architect/issues/66).

## Verification scope

Used JDK 11.0.31, Gradle 8.7 and cached RuneLite 1.13.10. Ran
`gradlew.bat build --offline --console=plain --continue` in isolated copies.
Each full build includes the JUnit suite, 150 standard and 1,800 aggregate
simulation scenarios, and four reference checks. No live RuneLite client
or remote dependency check was involved.

| PR | JUnit passed | Simulation scenarios completed | Reference reports matching | Build |
| --- | ---: | ---: | ---: | --- |
| #67 | 2,619 | 1,950 | 4/4 | Pass |
| #68 | 2,619 | 1,950 | 4/4 | Pass |
| #69 | 2,621 | 1,950 | 4/4 | Pass |
| #70 | 2,620 | 1,950 | 4/4 | Pass |
| #71 | 2,620 | 1,950 | 4/4 | Pass |
| #72 | 2,619 | 1,950 | 0/4 | Failed at baseline verification |

The combined build used local `10fc3e4`, the uncommitted editor changes
and the code and tests from #67, #68, #69 and #71. It passed 2,630 tests
and all four reference checks. This excluded PR README changes and used
the local versions of the overlapping #70 and #72 work. A patch check
against the working tree found conflicts in #70 and #72 and a README
conflict in #71.

| Source set | Highest local estimate | Room to 200,000 |
| --- | ---: | ---: |
| Local editor and cape work | 196,676 | 3,324 |
| Local work plus #68, #69 and #71 | 196,973 | 3,027 |
| Same with #67 | 197,315 | 2,685 |

These are main-Java estimates from `tools/review-size/check.cjs` calibrated
against 200,414 at `def1e85`. Tests, resources and tooling are outside the
estimate. Recheck the actual integrated tree and retain several thousand
tokens of margin before submission. Only the Hub can confirm the count.

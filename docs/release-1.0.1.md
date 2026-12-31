# Bank Architect 1.0.1

Prepared 30 December 2026 on top of
`10fc3e428a61dbf917937c559d647de17c3e019e`, including the existing editor
work. The published branch reviewed was `adb973f22fbd7a4611673c898b5ac067a0cc6194`.
This record describes the pre-publication checks for the combined update.

## What changed

- **Blueprint editor (#51, #52, #70).** Moving an item keeps the source tab
  open. Reset offers **Order only** and **Order and moved items** when a tab
  has saved destinations. Saving uses the preview and profile from before
  the dialog opened.
- **Blueprint import (#53, #55).** A full export can carry a BAv3 code
  with saved item order and destinations, including absent items. The
  recipient chooses the same preset and imports into a new profile.
  A damaged plan or order rejects the entire BAv3 code. The text export
  reveals item IDs and quantities. Use Tab Layout export for layout-only
  sharing. Older BAv1 and BAv2 layout codes still work. The README explains
  how to regain automatic ordering after saving a bank.
- **Saved positions (#56, #58, #71).** Moving a category in Tab Layout
  carries its captured items to the destination in their saved relative
  order, including absent entries. Existing unrelated placements stay put.
  Imcando hammer, Bruma torch and Amy's saw keep their slot across hand
  changes, including edits and recapture. Both forms remain distinct if
  present together. Accepted blueprints from prior rules remain readable.
- **Potions (#62, #69).** Main respects the saved potion choice and defaults
  to By family. Divine ranging, Divine super combat and Sanfew serum now
  keep their full bottles with the partial doses even without dedicated
  sort metadata. Manual order takes priority.
- **Recovery (#65, #68).** The starting total stays fixed with highlights
  enabled or disabled. The guide skips transfers when the numbered tabs
  cannot be repaired by those transfers alone. See the trade-off below.
- **Auto rearrange guidance (#66, #67).** Off by default. With next-move
  advice on, the guide adds one click to the inactive mode's estimate
  and uses the configured preference for ties. The player changes mode
  manually. Changing this setting preserves open editor drafts.
- **Placement (#54, #57, #59, #60, #61, #63, #64, #72).** Covers ancient
  cape variants and the equal-stat tie-break, elemental amulets and their
  components, the Dramen staff, Slayer bracelets and reviewed item
  classifications. Rules revision 13. Players still perform every bank move.

## Contribution review

The [six-PR review](reviews/github-feedback-2026-12-30.md) records the
original michaelcmelton revisions and isolated results. This single local
candidate incorporates the work from #67–72 and the four PRs below.
Tests cover manual mode changes, unavailable estimates, unsupported modes,
editor drafts and recovery without highlights. The review records earlier
findings against the individual PRs.

| Additional PR | Reviewed head | Decision |
| --- | --- | --- |
| [#53](https://github.com/PKoka5/bank-architect/pull/53) by mrdathh | `a03d4c3b71750332910cbacfbf211cf027249d11` | Integrate with strict round-trip validation. Reject mixed valid and damaged entries before writing a profile. |
| [#59](https://github.com/PKoka5/bank-architect/pull/59) by Janvdv | `dc8133a4db256e17800a90e96f3ee0ae8f0d6f0b` | Integrate the placement changes, extend coverage for #57 and regenerate the runtime registry. |
| [#61](https://github.com/PKoka5/bank-architect/pull/61) by salamaki-hc | `35403d28d3a704f124eefb910796a5cc13c0a559` | Group the Dramen staff with reusable teleports. |
| [#64](https://github.com/PKoka5/bank-architect/pull/64) by salamaki-hc | `88a19af2c6c9835afef865fa6a0c2b00fcb10252` | Integrate amulet ranking, generation and placement tests with cape changes. |

### Follow-up review on 31 December

The revised #72 (`6d064e2`) includes its own simulation references. The
combined release uses the reviewed references below, which also account
for placement and routing changes. The implementation of #58 was already
in the tested candidate when #74 (`7c8547a`) arrived. Added its regression
for exact tool IDs in different tabs and both tests from #75 (`5a90965`)
by michaelcmelton. They cover profile reloads, missing items and resetting
tabs containing duplicate placeholders. All three passed in the capture
suite. No runtime source changed after the in-game check. The separate
sorter refactor in #76 is outside this release.

## Verification

Windows, JDK 11.0.31, Gradle 8.7, JUnit 4.13.2, cached RuneLite 1.13.10.
The build requests `latest.release`. A fresh resolution may differ.

- Before the three follow-up tests, `gradlew.bat build --continue --offline --console=plain --max-workers=3`
  passed with 2,662 tests, zero failures and zero skipped. The notice tests
  cover opening, history, dismissal and restart. The 204- and 225-pixel renders were
  checked visually. The Updates panel reads its version from bundled history.
- The guide now counts misplaced copies while finding the first recovery
  move. Creating and filling tabs share a check that compares every section's
  item counts. Two new tests cover preserving duplicate copies in an earlier
  tab and receiving tab counts before item IDs.
- Before the routing change below, compared the guide before and after the refactor with a temporary local
  harness using seed 30122026. Each of 20,000 generated cases ran in both
  Swap and Insert with three observations per session. All 120,000 result
  rows matched byte for byte, including move details, progress, duplicate
  IDs and status. This comparison uses synthetic banks.
- Ran `compileItemRegistry` and checked the ranged/magic generator with
  `-Check`. It reproduced 437 ranged IDs and 453 magic IDs. The compiled
  registry changed 79 rows. The two additional Max cape IDs use seed data,
  retaining the existing simulation sample.
- Development artifact `build/libs/ironman-bank-architect-1.0.1.jar`,
  941,629 bytes, SHA-256
  `22d8c8d68adf8312da365ff14ae57011ae4fcca277fd3ffc8c90cfa38a4c3fdf`.
  The 268 entries include plugin metadata, release notes, compiled facts,
  seeds and candidate tables. Raw registry inputs, tests, research files,
  private exports and reports are excluded.

### Simulation baseline review

Compared all four reports with the local protocol 3 baselines at `10fc3e4`
before updating the fingerprints in `build.gradle`. The item universe
remains 32,612. All 150 standard and 1,800 aggregate scenarios completed
and all four fingerprints passed on the final build.

For the placement changes alone, replaying the sample linked 19 changed move counts to eight
seeds. Tab counts stayed the same throughout. Total moves changed from
12,212 to 12,201 and swaps from 5,343 to 5,330. Positive values below
mean additional moves for that sample.

| Seed | Changed item | Shuffled | Random tabs | Nearly sorted |
| --- | --- | ---: | ---: | ---: |
| 20260727 | 30105 Moon key half | +1 | 0 | 0 |
| 20260732 | 28837 Irit tar | 0 | +1 | 0 |
| 20260742 | 6589 White battleaxe | -2 | +2 | -4 |
| 20260749 | 31248 Belle's folly | +5 | +2 | -10 |
| 20260753 | 29918 Butler's uniform | -1 | +2 | +1 |
| 20260758 | 33074 Empty facility bottle | +3 | +3 | -4 |
| 20260760 | 7299 Clue key | -1 | +1 | +9 |
| 20260767 | 6014 Rosemary | -4 | 0 | -15 |

Standard Cleanup lost 6014, 7299, 31248 and 33074 and gained 29918.
Aggregate Cleanup lost 32 IDs and gained two Butler's uniform quest
variants, 29915 and 29918. Only the two totals changed in aggregate
metadata, from 9,218 to 9,188 distinct IDs and 46,920 to 46,770 occurrences.

### Recovery routing comparison

Holding the placement rules fixed, the new routing reduces total moves in
the 150 standard cases from 12,201 to 11,777. All 31 improvements and five
regressions were in random-tab banks. The remaining 114 cases were unchanged.
The target tab counts stayed the same. Transfers fell from 778 to 326 and
returns from 58 to 9. Collapses rose from 174 to 188 and tab creations from
702 to 716. The five longer routes were seeds 20260746 and 20260725 (+6),
20260757 (+2), 20260742 and 20260718 (+1). This is a sample, with no
guarantee that the guide finds the shortest route for any particular bank.

## Plugin Hub review size

The [estimator](../tools/review-size/README.md) passed both normalizer tests.
Calibration is 200,414 at `def1e856e101ff0e57dd96adccab2cf1d886b076`.

| Tokenizer | Preserved whitespace | Collapsed outside literals |
| --- | ---: | ---: |
| cl100k_base | 191,192 | 194,674 |
| o200k_base | 191,421 | **194,906** |

The highest local estimate leaves 5,094 tokens to the strict 200,000 limit.
It covers main Java only. Resources, generation tools, tests, build settings
and documentation were assessed separately. Only the Hub can confirm the
official count. Recheck the exact submission source before publication.

## In-game check, 31 December 2026

The owner reported that the combined candidate looked good after the local
RuneLite 1.13.10 run. No in-game problems were reported. The JAR checksum
still matches the build recorded above. The owner gave overall feedback
without confirming individual scenarios, so the checklist remains available
for targeted retesting.

Use a spare profile for the import and reset checks. Keep the original layout
available and perform all real bank actions manually.

- [ ] On Main and Ironman, analyze a bank with placeholders, open the
  preview, scroll and switch profiles. Open Updates and dismiss the notice.
- [ ] Move several items in the editor. Verify the source tab stays open.
  Try both reset choices on separate copies. Check that bank-menu corrections
  survive and that resetting all saved tabs restores automatic order.
- [ ] Save the current bank, combine two categories and move a whole tab.
  Reopen it without restarting. Check item order, absent items on return
  and a tool switched between hands.
- [ ] Copy a Blueprint Export and import the text and closing code separately.
  Check duplicate names, a full profile list, a mismatched preset and a
  damaged BAv3 entry. Existing profiles must survive. Try an older layout
  code and confirm it carries no saved item positions.
- [ ] On Main, compare By family and Grab area with automatic ordering.
  Check full bottles after the third row, partial doses and food. Check
  ancient capes, elemental amulets, Dramen staff and Slayer bracelets if owned.
- [ ] With misplaced items, check that recovery advances against a fixed
  total with next-move highlights on and off. Check an extra tab that must
  collapse, a bank search and a return to All items.
- [ ] Start in Swap and Insert with Auto off. Enable Auto with next-move
  advice on, switch manually when prompted and confirm the click adds no
  drag. Try both tie preferences and finish the route.

## Release status

Keep the combined update in one Plugin Hub submission. Rebuild and
verify from the exact authorized release commit before submitting.
This check used the working tree and warm caches. The collaborator request
[#73](https://github.com/PKoka5/bank-architect/issues/73) remains a separate
owner decision. No repository permissions were changed.

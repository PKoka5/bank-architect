# Item classification review from a real Ironman bank

7 December 2026. Placements were checked item by item against a real Ironman bank
export, with each function verified on the OSRS Wiki. The wiki revision is in each
override note. Related: [#57](https://github.com/PKoka5/bank-architect/issues/57)
(Bolt of cotton) and [#58](https://github.com/PKoka5/bank-architect/issues/58)
(kept positions of swapped off-hand tools, not changed here).

## What changed

Only canonical item IDs were changed. Cert and placeholder definitions keep their
entries. `compileItemRegistry` changed **72 records**, all listed in the override
file under "Bank review 2026-12-07" and the moon key, uniform, off-hand and
closed/open container blocks.

| Family | IDs | Before | After |
| --- | --- | --- | --- |
| Battleaxes, bronze to adamant and white | 1375, 1363, 1365, 1367, 1369, 1371, 6589 | `SKILLING` (Resources) | `GEAR / weapon` |
| Salamanders | 10149, 10146, 10147, 10148, 28834 | `CLEANUP` | `GEAR / weapon` (two-handed) |
| Salamander tars | 10142–10145, 28837 | `HERBLORE` (clean herb) | `GEAR / ammo` (the wiki lists the ammo slot) |
| Goat horn, goat horn dust | 9735, 9736 | Cleanup, Resources | Herblore, secondary (same split as unicorn horn) |
| Shark lure | 30900 | Food | Fishing bait |
| Sailing fibres, yarns, bolt of cotton | 31457, 31460, 31463, 31466, 31469, 31478 | Cleanup / Ammo | `SKILLING / textile` |
| Treasure Trail keys | 2832–2840, 3606, 3608, 7297, 7299, 7302, 19761, 19812 | Cleanup | `CLUE / treasure-trail` |
| Moon key and halves | 30105, 30107, 30109 | Resources | As the crystal key family |
| Butler's uniform (Death on the Isle) | 29914–29916, 29918 | Bottom in Combat, top in Cleanup | Both Quest Items |
| Functional items found in Cleanup or the wrong skill tab | 18 IDs, e.g. Belle's folly, Beef, Quetzal feed 29307, Gem satchel/tote, Facility bottles, Bottomless milk buckets, Ent branch | various | see override notes |
| Bruma torch (off-hand) | 29777 | Cleanup | `TOOL / light-source`, like 20720 |
| Gem pouch, satchel, tote, sack (closed and open) | 33384, 33386, 33389, 33392, 33393, 33395 | Resources | `TOOL / resource-container`, like the satchel and tote |
| Divine rune pouch, and (l) | 27281, 27509 | Cleanup (Main preset) | `RUNE / rune-container`, like 12791 and 24416 |

Amy's saw (off-hand) 29774 joins `tool.construction` directly after Amy's saw. No
other family member moves; the `OrderedItemFamiliesTest` fingerprint records this.

Deliberately unchanged: Swamp tar and Yew roots (real Herblore secondaries), the
Immature tecu salamander (no use), the Tarnished battleaxe (not a weapon until
polished), Quetzal feed 28975 and the Blood Moon Rises key halves (quest items).

Belle's folly and the salamanders already reach Combat in game through runtime
equipment stats. Their overrides keep the bundled data correct without them. The
battleaxes and tars were not rescued by that fallback.

## Tests

`BankReviewMisclassificationTest` pins the expected tag for every reviewed ID and the
counterexamples above, for both presets, both Alch modes and placeholders. Mithril
and Adamant battleaxe follow the literal Fixed Alch list. It also checks that each
off-hand tool lands in the same tag as its main-hand variant, and that each divine rune
pouch lands with its rune pouch. Every other closed/open container pair (coal bag, herb
sack, seed box, log and forestry baskets, fish barrel, hunter pouches, reagent pouch)
already shared a tag. The Fish sack barrel stays in Tools: unlike the fish barrel it is
worn in the cape slot.

`real-bank-fixture-2026-07-19.tsv` changes one row: Quetzal feed 29307 moves from
Seeds & Farming to the Main tab (Teleports). Its Farming placement was inferred from
the constant `HG_SEEDSACK`; the wiki describes a quetzal whistle charge.

## Reviewed simulation change

The container and rune pouch fixes do not change any report: none of the eight IDs
appears in the simulated banks.

All four reports were compared with outputs from unchanged `main` (`adb973f`):

- `report.tsv`: all 150 banks still complete. Move counts change in eight seeds, in
  both directions, because items now belong to different tabs.
- `cleanup-review.tsv`: Empty sack, Black salamander and Tecu salamander leave Cleanup.
- `aggregate/cleanup-review.tsv`: 26 reviewed IDs leave Cleanup; Butler's uniform 29918
  enters it as a quest item.
- `aggregate/metadata.tsv`: 9,256 → 9,231 distinct IDs, 46,770 → 46,653 occurrences.

Not checked: the game client, and a new review-size estimate (no main Java changed).

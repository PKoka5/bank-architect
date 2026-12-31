# Bank Architect

Bank Architect is a read-only RuneLite sidebar plugin for planning an organized
Main or Ironman bank. It scans the bank you have open, creates a deterministic
blueprint for the items you own, and can highlight one safe manual move at a
time. You remain in control of every bank action.

Choose **Ironman — All-Round Bank**, **Main — All-Round Bank**, or your saved
custom preset from the single chooser at the top of the sidebar. Both bundled
presets sort owned items into ten purpose-driven destinations. Editing a bundled
layout creates a custom preset, preserving the original defaults.

Main groups runes and teleports in one tab, all combat styles together, complete
4–3–2–1 potion families before incomplete families, and herbs, seeds and unfinished potions by stage. Ironman
puts complete recipe rows first, then compact incomplete ingredients by kind. Both use the same reviewed
Alch modes: Flexible checks replacements and protects functional gear; Fixed
always sends items on its exact list to Alch. Personal corrections take priority.
Main also groups all regional diary reward tiers and the diary cape with
Teleports; this placement does not imply every tier has its own teleport.

Combat keeps the best owned Melee, Ranged and Magic gear at the front, with remaining sets
arranged vertically in combat-style and progression order. Loose alternatives
group by style and equipment slot. Teleport tablets group by their reviewed
icon colors, alphabetically within each color. Saved manual orders take priority.
The general Ranged head slot prioritizes Ranged strength and attack bonuses before
defence/tier tie-breakers. An Archer helm therefore beats an imbued Slayer helmet
for this general setup; Slayer task gear remains available as an alternative.
The existing Bowfa and Crystal armour combination keeps its contextual priority.
For an odd number of complete potion families, four real food or utility items
can finish the row so incomplete families start below it. If those items are
unavailable, the incomplete section uses the remaining half-row. The bank stays dense.

Taking out gear while leaving its placeholders preserves established Gear/Alch
placement during the same RuneLite session, including when new items are deposited.
Reviewed Alch stock keeps its destination when it becomes a placeholder, including
after restarting. Known tool, staff, Mystic-colour and slash-weapon replacements
also accept bank placeholders; reviewed armour accepts a higher exact tier of the
same style and slot. Unreviewed stock retains conservative quantity, value and
actual-ownership checks. Changed facts or preferences trigger reassessment. Use a
saved current-bank blueprint to preserve your chosen arrangement across restarts.

## Installation

Install from the RuneLite Plugin Hub:

1. Open RuneLite's configuration sidebar and select **Plugin Hub**.
2. Search for **Bank Architect** and choose **Install**.
3. Open the **Bank Architect** sidebar tab.

Bank Architect has no separate installer, account, or external service.

The planner targets the standard eight-column bank. Custom sixteen-column grids
from bank-resizing plugins are not currently supported.

## Ironman — All-Round Bank workflow

1. **Scan:** open your bank and select **Analyze Bank**. The plugin reads the
   open bank through supported RuneLite APIs.
2. **Review the blueprint:** select **Open Blueprint** to inspect the proposed
   Main section and nine purpose-driven tabs. The blueprint preserves owned
   item IDs, quantities, and real placeholders; it does not invent missing
   items or blank slots. Enable **Assign Categories** to tint items with their
   planned destination colour and show the legend beside the bank. This works
   in any bank view; the temporary blueprint preview replaces these colours
   while it is open.
3. **Prepare the bank:** open the vanilla **All items** view and clear bank
   search and bank-tag filters. Either rearrange mode works; **Insert** mode
   usually needs fewer drags than **Swap** and the guide reports both counts.
   Enable **Auto rearrange guidance** with **Show next manual move** to compare
   remaining drags plus one click for switching modes. **Auto tie preference**
   decides equal totals. Switch modes manually when prompted.
4. **Follow manual guidance:** select **Sorting Guide**. The overlay describes
   one supported manual tab or item move at a time. Where suitable, it suggests
   moving neighboring tabs as a whole to preserve their contents. You perform
   every collapse, drag, swap, and drop yourself.
5. **Finish sorting:** the guide re-reads the bank after each manual action and
   advances only when the observed state is safe and consistent with the plan.

You can also copy the text blueprint for personal review without starting the
move guide.

### Preview the blueprint on your bank

With your bank open, **Open Blueprint** also previews the blueprint
over the bank's item area, using its current background and normal item spacing.
The native tab row, Bank Tags, scrollbar and bottom controls stay visible.
Use the bank's own tabs to switch views without ending preview. **Main / All
items** shows the Main section followed by all planned numbered tabs, with each
section starting on a new row. Empty numbered destinations are skipped, as in
the real bank. Scroll over the item area to inspect the planned rows; each view
remembers its preview scroll position. Draft edits are visible before saving;
**Undo** and **Cancel** restore the earlier view.

The **Preview on bank** checkbox switches this temporary view on or off.
Other bank clicks dismiss the preview and consume that gesture; subsequent
clicks use the real bank normally. Dragging a native bank tab ends preview and
leaves that manual gesture to the real bank. Closing the blueprint or bank also
ends preview. It never moves items or creates a usable virtual bank. The manual
sorting guide resumes when preview ends.

## Correcting a classification

Classification fails closed, so an item the bundled data cannot place
confidently lands in **Storage & Cleanup** rather than being guessed into a tab
from a name resemblance. When that is wrong, or when you simply want an item
somewhere else, you can say so:

1. Select **Assign Categories** in the sidebar.
2. Right-click the item in your bank and choose **Bank Architect**, then the tag
   you want it on.
3. Select **Analyze Bank** again to rebuild the blueprint.

The menu lists tags rather than the ten bundles, so you can be exact: you can say
an item is a *Secondary* rather than only that it is Herblore. The item then goes
wherever you have put that tag, so a correction and your tab layout can never
disagree.

Your correction wins over every automatic rule and is stored locally with the
plugin's settings, so it survives a client restart. Corrections you made before
the bundles were split still work. **Reset Corrections** clears
them all; choosing **Use automatic classification** clears a single item.
Corrections apply to the real item, so making one on a placeholder works too.

The blueprint tooltip shows the chosen placement and independently reviewed
usage roles where available. Clue, quest and alternative-storage hints explain
what to check before removing an item; Storage & Cleanup is a review destination,
not a claim that an item is safe to discard. Items with known additional uses
stay out of the automatic outclassed-gear selection. Your own assignments still win.

In the main tab, assigning an
item to Frequently Used also changes its sorting role, even when its original
classification is Currency. A tag selects a group; it does not fix an exact slot.

## Editing individual blueprint items

**Review changes** compares destinations and relative item order
against a saved reference or accepted blueprint. New and absent bank entries
are counted separately; quantity changes, placeholders and shifted slot numbers
do not create false order changes. Tooltips explain the placement rule.

Choose **View proposal** to inspect the latest recommendation without changing
your active guidance. **Keep this proposal** saves its real-item order, categories
and tabs locally. From Main or Ironman, this creates a Custom profile. New items
append to their matching tab; absent items regain their saved place on return.
Empty planner cells are excluded, so the saved preview may become more compact.
Moving a complete tab carries its kept item order and destinations with it.
Other personal setting changes pause the snapshot and take priority. Accepting another
proposal replaces the snapshot, including saved entries currently absent.
**Remember reference only** establishes a comparison without fixing positions.
The bank must stay open and match the analysis when accepting or remembering.

To return to automatic recommendations, open **Tab Layout** and choose
**Forget kept blueprint**. Confirming removes only the active profile's kept
proposal, preserving its tab layout, corrections and saved item orders. This
control also works when a damaged or unsupported proposal blocks analysis.

Flexible Alch tooltips name the recorded replacement that triggered the rule,
including when it is a bank placeholder. Armour progression and full-stat
comparisons have distinct explanations. Fixed-list and retained decisions keep
their own reasons; they do not invent a replacement.

After an update, the first sidebar opening shows **What's new**. Select
**Got it - continue** to return to the normal plugin. This is remembered locally
for that release; release notes are bundled with the plugin and require no network request.

The three header icons provide **Updates** (all bundled release notes), **Settings**
(this plugin's RuneLite configuration), and **GitHub issues** (a new issue in your
browser). Reading update history preserves your blueprint and does not dismiss
an unread update notice. **Copy Blueprint Export** includes bank contents,
quantities and saved positions, even for items currently absent. Check the
clipboard text before sharing it in a bug report.

Open **Open Blueprint**, select a tab, then **Edit this tab**. Click an item to select
it with a green border, choose **Swap** or **Insert**, then click the target slot.
Swap exchanges the two items. Insert puts the selected item at the clicked slot
and shifts the items between them. Click the selected item again to deselect it.
For example, place coins first and platinum tokens second. To move an item to another tab, drag it onto
the destination tab's header or use **Assign category...**. The item appends to the end of that tab
while your current tab stays open, so you can keep moving items; open the destination tab to place it
precisely. If that tab holds multiple tags, choose the destination tag; an empty tab needs a tag
assigned in Layout first. Clicking an item without **Edit this tab** shows this reminder.

**Undo** reverses a draft move, **Cancel** discards the draft, and **Save** stores
all changes together for the active profile. Export and guidance use the saved
blueprint. A changed bank or profile requires reopening Edit before saving.
You still move every real bank item manually.

Manual item order takes priority over automatic shapes and block arrangements.
Absent items keep their saved relative positions for when they return. New items
append. The Imcando hammer, Bruma torch and Amy's saw keep their saved positions
when switched between hands. If both forms are present, each keeps its own identity. **Reset tab order** restores automatic ordering. When items were moved into
that tab, it asks whether they keep that destination (**Order only**) or return to
their own categories (**Order and moved items**). It always preserves category
corrections made through the bank menu. A saved cross-tab destination becomes inactive if you change that item's
category correction or move its destination tag to another tab.

## Choosing your tab layout

### Keep your own order in a tab

Open **Open Blueprint**, select a tab, and enable **Keep current order**. The
guide still helps move items into and out of that tab, but accepts your current
item order instead of asking you to rearrange it. Normal moves to the tab header
append incoming items. Other tabs continue to follow their blueprint order.

The blueprint grid shows the saved or automatic arrangement; the selected tab's
status explains when guidance follows your actual bank order. Disabling the
option restores that arrangement without deleting saved item positions or
cross-tab assignments. The option also works for Main and empty destinations.

Changes are saved locally. Use **Tab Layout > Save as** to include the choices
in a named layout; switching layouts restores that layout's choices. Layout
share codes include these choices. Only a full Blueprint Export includes saved item positions.

### Use your current bank as the blueprint

After manually adjusting your bank, keep it open and select **Open Blueprint**,
then **Save current bank...**. Enter a name. The plugin saves Main, all numbered
tabs and their current item order as a new active layout, preserving your previous
layout. Existing names get a numbered suffix.

Analyze again or reopen the bank: these saved positions remain the target, including
mixed-category tabs and placeholders. Missing items keep their saved positions for
when they return; new items follow their automatic category placement and append.
Moving a category to a different tab in **Tab Layout** moves its captured items together,
keeping their relative order. Individual bank-menu corrections leave captured positions in place.
**Assign category...** in the item
editor can move an individual item again, and **Reset tab order** with **Order and
moved items** releases the saved positions in that tab. Use the header preset chooser to switch back to your previous layout.

Remove bank fillers before saving. If bank contents, the active layout or the
analysis changes while saving, nothing is overwritten; analyze and try again.
To return a captured layout to automatic sorting, use **Reset tab order** on
each tab with saved positions and choose **Order and moved items** when prompted.
Your tab layout and bank-menu corrections stay in place.

### Transfer a saved blueprint

Select **Copy Blueprint Export** in the blueprint window. On the receiving
profile, choose the same base preset, then paste the entire text or its final
share code into **Import Blueprint** or **Tab Layout > Import**. Imports use a
new name, adding a number if needed. Finish or cancel any open edit first.

The closing `BAv3` code includes the layout, saved item order and destinations
from the editor or **Save current bank**. It does not import quantities,
personal settings or the separate **Keep this proposal** snapshot. A blueprint
without saved positions uses a regular layout code. Older exports without a
code cannot be imported. Use **Tab Layout > Export** to share only the layout.

### Arrange categories

The blueprint fills the bank's main section and nine tabs. You decide which
categories go where:

1. Select **Tab Layout** in the sidebar, under the destination icons.
2. The list is organised tab by tab: **Main section**, then **Tab 1** to
   **Tab 9**, each showing what is on it.
3. Every tab has a dropdown listing the categories and tags that are not on it
   yet, each with the tab it currently sits on. Pick one to move it here. The
   no-entry button beside a tag takes it off and sends it to the Storage &
   Cleanup tab.
4. Arrows beside a tab heading move the whole blueprint tab up or down. Arrows
   beside an individual tag decide which tag comes first within its tab.
5. Every change is saved as you make it and the blueprint is rebuilt straight
   away. **Reset to default** puts the preset arrangement back.

The destination icons above the list carry their own numbers — **M** for the
main section, then **1** to **9** — and the count of what lands on each, so you
can see the shape of the bank while you build it.

### Move complete blueprint tabs

In **Tab Layout**, use the up/down arrows beside **Main section** or a numbered
tab's heading. Each click inserts that whole destination one position earlier or
later, shifting the neighboring destination. Main can participate, and empty
destinations can move too.

The move carries all assigned tags, **Keep current order**, saved item order and
captured item destinations together. Missing saved items retain their positions
for when they return. Other saved profiles, item corrections and sorting
preferences keep their own settings. Editing a bundled preset creates a Custom
layout; the original preset remains available.

This rearranges the blueprint. Follow the manual sorting guide to make the real
bank match it; no actual bank tab or item moves automatically.

### Saving and sharing a layout

The header preset chooser lets you keep several versions of your bank.
The bundled **Ironman** and **Main** presets always stay available. Editing a
bundled layout creates a **Custom layout**; selecting a bundled preset restores
its defaults. Saved customs keep their own layout preferences and corrections.

- **Save as** stores the current layout under a name.
- **Export** copies it to your clipboard as a share code you can paste anywhere.
- **Import** accepts layout codes and Blueprint Exports. A full profile list
  must have a free slot before import can succeed.
- **Delete** forgets a saved layout. The bundled one cannot be deleted.

A share code looks like `BAv1~Maugor setup~frequently-used+runes|gear|...` — the
tag names stay readable on purpose, so a code that has lost something can be
spotted by eye rather than only failing mysteriously. Nothing is uploaded: the
code goes to your clipboard and you decide where it goes next.

### Categories and tags

The preset's ten categories are bundles. Each splits into tags you can place
separately, so runes need not follow teleports and food need not sit with
potions. Any number of tags may share a tab, and a tab left holding none is
simply not created — so you can keep the main section empty as a place to dump
loot and sort it later. Every tag always has a tab, so nothing falls out of the
blueprint.

Some bundles are laid out as a whole: the Herblore tags form recipe rows, the
resource tags follow their skill zones, and combat gear builds equipment columns. Those
layouts survive as long as the tags stay on one tab. Split them across tabs and
each side is arranged on its own, which loses the rows rather than breaking
them — a trade you are free to make.

### Layout choices

**Tab Layout** offers Combat layout choices and the **Gather outclassed gear**
checkbox. These choices also have corresponding RuneLite configuration settings.
A bank tab cannot hold an empty slot, so columns and rows only keep their shape
when real items fill the grid.

- **Best in slot** builds full vertical Melee, Ranged and Magic equipment
  columns. Other armour sets stay vertical, with real loose gear filling the
  space around them. Very small banks stay compact when columns cannot fit.
  **Sets together** and **List** provide alternative arrangements.
- In RuneLite's Bank Architect settings, **Complete Herblore recipe rows**
  controls Ironman Herblore. On builds complete eight-item recipes first, with
  remaining ingredients compactly by kind. Off puts all ingredients by kind.

The default Combat front gives general Strength gear and raid weapons a reviewed
navigation priority. Torva leads the melee armour column when present; Oathplate,
Inquisitor and tank sets remain together vertically. Slash, stab, crush and
special-attack weapons form separate groups outside existing armour sets.
When Bowfa leads the ranged column, owned Crystal armour accompanies it.
Shared pieces occupy one physical slot. These are bank placement choices;
content-specific setups still matter, and personal blueprint choices take priority.

Reviewed Fractured Archive rewards have explicit item roles: Obligator is a Crush
weapon, Ascension crossbows use their own bolt family, and Zorya's tome is a Magic
weapon. Rondache stays available as a defensive alternative. Archivist's folios
join Teleports, charge/upgrade materials join Loot, and Living record capes join
Cosmetics. The new Ascension bolts are separate from ordinary bolts on the Fixed
Alch list. These placement rules do not claim one universal best DPS setup.

**Gather Alch items** enables the selected sorting mode for the separately
placeable **Alch** tag. Main and Ironman use the same rules. In **Flexible**, the best
owned reviewed gear stays; Rune and Adamant axes move when a better axe is recorded in the bank,
elemental staffs preserve rune supply, and equivalent ordinary Mystic colours
keep one stable variant. Dragon halberds count as Alch stock by default.
Ordinary d'hide bodies and chaps need a full equipment-stat replacement: a higher
Ranged tier alone does not replace their Magic defence or hybrid use. Suitable
blessed or fortified Masori pieces can qualify, including higher-tier placeholders.
Unreviewed duplicates need conservative stat/value evidence. Personal item
choices always win. Turn gathering off to retain the normal categories.
Rune maces remain outside automatic Alch when a real Scurrius' spine is present
and no Bone mace, including its placeholder, is recorded in the bank.

**Alch sorting** offers **Flexible** (the existing default) and **Fixed list**.
Choose it in Tab Layout or the plugin's Combat settings. The gathering checkbox
still turns automatic Alch suggestions off. Switching modes keeps Ironman or
Main selected and remembers each one's preference separately. Saved Custom
presets keep their own mode. Layout edits still create a Custom copy with the
current Alch mode.

Fixed list always sends its 105 exact ordinary item IDs to Alch: selected Mithril,
Adamant and Rune equipment/tools, Dragon equipment, battlestaves, d'hide bodies,
Yew/Magic longbows, normal/dark/light Mystic and enchanted Onyx bolts. It does
not check BIS, upgrades, special attacks, rune supply, crafting roles, quantity
or item values. Listed items and their placeholders go to Alch even when they
are your only gear of that kind. Other items do not enter Fixed through surplus
rules. Flexible retains the existing replacement and functional protections.

Fixed does not include bars, unfinished products, chest keys or arbitrary items
from reward chests. Ordinary Dragon scimitars and Dragon halberds are included;
Flexible retains its existing rules for them. Personal corrections,
active saved destinations and captured physical layouts retain priority in both
modes. Layout share codes continue to share the tag plan; they do not encode
sorting preferences.

Main and Ironman place finished arrows, bolts (including Bolt rack), darts and
cannonballs in their own **Ammunition** group in the Loot tab by default,
including placeholders. Move that group through Tab Layout to place it in Combat
or another tab without moving Slayer & Boss Loot.
They form separate groups in that order, using the existing ammunition tiers;
Alch items stay together afterward. Components and the Bolt pouch keep their
existing roles. Assign an item to **Combat Gear** or
**Ammo Slot Equipment** to keep the original Combat role. Existing captured banks,
valid saved editor destinations and relocated Ammo Slot Equipment groups retain
the player's choice. Older plans place the new group beside their existing loot.
Saved combined Loot block orders that explicitly arrange ammo stay intact until
reset; an explicit new Ammunition order or destination takes priority.
Moving a whole blueprint tab also retains the existing ammunition placement
choice; it does not bring default Drops ammunition back into Combat.

### Two ways to arrange Herblore

Ironman's default Herblore tab starts with each **complete recipe row**: grimy
herb, clean herb, seed, unfinished potion, secondary, then the 3, 2 and 1 dose.
Incomplete recipes follow by kind: grimy herbs, clean herbs, seeds, unfinished
potions, secondaries and doses. Placeholders count as present; no missing items
or empty cells are invented.
Main starts with dense runs by kind. **By family** (the Main default) keeps finished
potions in 4–3–2–1 dose order. **Grab area** puts full potions first and sends
partial doses to **Part Doses**, after food in the default layout. A saved item
sequence still takes priority until you reset that tab's order.

Move **Part Doses** onto the tab that holds **Potions** and it changes to
**runs by kind** instead: grimy herbs, clean herbs, seeds, unfinished potions
and secondaries. This keeps ingredients compact when the finished doses are
stored with your other potions. To use compact ingredients while keeping doses
in a separate tab, disable **Complete Herblore recipe rows** in the settings.

Reordering only decides where a category goes. Which items land in it, the
corrections you have made, and the layout inside the tab are all unchanged, and
each destination keeps its colour so rearranging one tab does not recolour the
rest. Your layout is stored locally with the plugin's settings and survives a
client restart.

## Safety and privacy

Reviewing this for the Plugin Hub? [docs/for-reviewers.md](docs/for-reviewers.md)
points at the files that touch live client state and answers the usual
questions about the bundled data, the menu entries, and threading.

Bank Architect is analysis and guidance software, not bank automation.

- It reads the open bank through supported RuneLite APIs and draws a sidebar,
  blueprint dialog, and input-transparent guide and destination-colour overlays.
- While **Assign Categories** is on it adds its own options to the bank
  right-click menu. Those options only record your choice in local settings;
  they perform no bank action.
- It never clicks, drags, types, sends packets, changes widgets, manipulates
  game state, or performs bank actions.
- It does not use reflection, native code, external processes, runtime network
  requests, analytics, telemetry, or external services.
- It does not read the player's inventory or equipped items.
- The player always performs and confirms every bank move manually.

The destination-colour overlay only draws, so it has no such gates and stays
available in any bank view. Only the move guide, which makes claims about what
is safe to drag next, fails closed.

Guidance fails closed when it cannot safely interpret the bank. In particular,
it pauses unless the bank is open in vanilla **All items** with search and
bank-tag filters cleared. It also pauses on unsupported tab states, unsafe
geometry, or a bank view that no longer matches the expected plan. Each advised
move is verified against the bank change you actually made — in Swap mode an
exchange, in Insert mode a single-item shift — and guidance pauses rather than
guessing when the observed change is something else.

The generated blueprint stays in the running client. Bank Architect does not
upload bank contents or send them to the OSRS Wiki or another service.

## Local data

Classification and sorting use curated datasets bundled inside the plugin jar.
Their sources, retrieval dates, revisions, and licences are pinned in the
repository. There are no runtime Wiki calls and no remotely updated rules.
Unknown or weakly supported classifications fail closed into the
**Storage & Cleanup** review tab instead of being confidently routed from a
name resemblance. Your own corrections are the way out of that tab and are the
only classification input that is not bundled with the plugin.

## Current limitations

- **Ironman**, **Main** and saved custom presets are selectable. Internal
  PvM, PvP and Skiller foundations are not available in the interface.
- Roadmap features that still require complete pinned data or a maintainer
  policy are not presented as shipped. This includes GE-value loot ordering
  and selectable additional presets.
- Storage & Cleanup is a deliberate review destination. It can contain an item
  the player chooses to keep; the plugin never drops or removes anything. Items
  that land there wrongly can be reassigned by hand.
- Manual guidance supports only the bank states and move types it can validate
  safely. It pauses rather than guessing.

## Screenshots

The layout editor, where you decide what goes on each tab. Every tab lists what
is on it and has a dropdown to add a category or tag; the arrows order a tab that
holds more than one, and the no-entry button takes one off:

![Tab layout editor](docs/screenshots/tab-layout.png)

Assign mode, which tints every bank item with the colour of the tab it is planned
for and names the tab in the legend. Right-clicking an item here offers the tags,
so you can correct one that landed wrong:

![Assign mode colouring the bank by destination](docs/screenshots/bank-assign-mode.png)

The generated blueprint, with the Main section and the tabs your layout produced:

![Bank blueprint dialog](docs/screenshots/bank-blueprint.png)

The sorting phase inside a planned tab: green for slots already right, and one
highlighted MOVE/DROP pair at a time with the remaining insert count (in Swap
mode the same grid highlights a FROM/TO swap and an estimated count instead):

![Sorting guidance inside a planned tab](docs/screenshots/bank-guide-sorting.png)

Recovery, for when an item ends up somewhere the blueprint did not plan. The
guide names the item and where to drag it back to rather than giving up:

![Recovery guidance for a misplaced item](docs/screenshots/bank-guide-recovery.png)

## Support

Questions, bug reports, and suggestions go through
[GitHub Issues](https://github.com/PKoka5/bank-architect/issues).
Bank Architect is a third-party Plugin Hub plugin; RuneLite itself does not
provide support for it.

## Development

The project targets Java 11 and follows RuneLite's standard Plugin Hub project
layout.

Start with [MAINTAINING.md](MAINTAINING.md) for item updates, saved-data
compatibility, release checks and issue triage. The supported scope is Main and
Ironman on eight columns. The [completion plan](docs/plans/finish-1.0.md)
records the original finish criteria. With the owner's 1.0.0 release decision,
maintenance focuses on bugs, compatibility and reviewed item corrections;
there is no fixed release schedule or commitment to expand features.

Run the tests:

```powershell
.\gradlew.bat test
```

Run the full regression gate before releasing:

```powershell
.\gradlew.bat check
```

`check` (and therefore `build`) runs the tests and `verifySimulationBaselines`.
The latter regenerates the fixed-seed simulation reports and checks all four
reviewed SHA-256 fingerprints. Only line endings are canonicalized to the CRLF
reference, so the check also works with LF checkouts. A mismatch fails the build;
inspect the behavior change rather than automatically replacing the hashes.
Run simulations with custom `-Psim...` parameters separately from this gate.

The potion, farming, gear, tool/outfit, and resource layout families are ordered TSV resources under
`src/main/resources/com/pkoka5/ironmanbankarchitect/catalog/`. Their row and
member order is part of the shipped layout. Extraction regression tests also
check fingerprints of the original Java tables, independently of simulations.
Barrows rows preserve equipment-part and degradation-state order. Tool and resource
groups deliberately allow overlap across rows, while duplicate IDs within a row
are rejected. Layout geometry remains in Java.

Required catalog and item-set resources load on first use and retain a clear
analysis failure if missing or invalid, instead of poisoning static initialization.
Empty tables and malformed or duplicate records are rejected; parser tests cover
these failure paths. All data stays bundled locally; no runtime downloads occur.

Static item classifications are compiled ahead of time. After changing their
development inputs, explicitly run `./gradlew compileItemRegistry` and review
the generated table; normal tests reject stale output. The complete workflow
is documented in [Compiled item registry](tools/research/melee-bis/COMPILED-REGISTRY.md).

The development Melee primary selector uses reviewed exact candidates for all
ten equipment positions. It prefers the owner's general one-handed setup;
specialists stay available separately. Real stats compare compatible candidates,
and incomplete groups use a reviewed fallback order. These preferences do not
provide Alch evidence. Research, exclusions and regeneration instructions are
in [Melee candidates](tools/research/melee-bis/README.md).

Start the local RuneLite development client:

```powershell
.\gradlew.bat run
```

The pinned data-source manifest is
[`item-sort-metadata-sources.tsv`](src/main/resources/com/pkoka5/ironmanbankarchitect/catalog/item-sort-metadata-sources.tsv).

### Combat layout verification

The automatic Combat planner has three primary styles, without a fixed Prayer column. Best rings and weapons stay near the front. Remaining armour and functional weapon groups occupy contiguous style sections; sets prefer vertical columns and use complete compact rectangles or canonical runs when their own dense section is too small. Condition variants stay with their canonical equipment slot.

Cannon components move together to Tools, with separate normal and ornamented finish groups. Cannonballs and other ammunition keep their Drops destination. Personal category corrections and saved physical order win over automatic defaults. Independent development quality reports are documented in tools/research/combat-layout-simulation/QUALITY-REPORT.md.

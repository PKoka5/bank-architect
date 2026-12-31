package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;
import com.pkoka5.ironmanbankarchitect.bank.*;
import com.pkoka5.ironmanbankarchitect.catalog.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/** Reviewed 2026-12-07 against OSRS Wiki infoboxes: weapons, salamander ammo, Herblore, Sailing textiles and clue keys. */
@RunWith(Parameterized.class)
public class BankReviewMisclassificationTest
{
	private static final Map<Integer, String> EXPECTED_TAGS = new LinkedHashMap<>();
	static
	{
		for (int id : new int[]{1375, 1363, 1365, 1367, 1369, 1371, 6589}) EXPECTED_TAGS.put(id, "gear");
		for (int id : new int[]{10149, 10146, 10147, 10148, 28834}) EXPECTED_TAGS.put(id, "gear");
		for (int id : new int[]{10142, 10143, 10144, 10145, 28837}) EXPECTED_TAGS.put(id, "ammunition");
		EXPECTED_TAGS.put(9735, "herblore-other");
		EXPECTED_TAGS.put(9736, "secondaries");
		EXPECTED_TAGS.put(30900, "raw-resources");
		for (int id : new int[]{31457, 31460, 31463, 31466, 31469, 31478}) EXPECTED_TAGS.put(id, "raw-resources");
		for (int id : new int[]{2832, 2834, 2836, 2838, 2840, 3606, 3608, 7297, 7299, 7302, 19761, 19812})
			EXPECTED_TAGS.put(id, "clues");
		for (int id : new int[]{30105, 30107, 30109}) EXPECTED_TAGS.put(id, "boss-loot");
		for (int id : new int[]{29914, 29915, 29916, 29918}) EXPECTED_TAGS.put(id, "quest-items");
		EXPECTED_TAGS.put(31248, "gear");
		EXPECTED_TAGS.put(33124, "collection-log");
		EXPECTED_TAGS.put(29307, "teleports");
		for (int id : new int[]{33387, 33390, 33089, 33091}) EXPECTED_TAGS.put(id, "containers");
		// Every Sailing gem container, closed and open.
		for (int id : new int[]{33384, 33386, 33389, 33392, 33393, 33395}) EXPECTED_TAGS.put(id, "containers");
		for (int id : new int[]{33074, 33077}) EXPECTED_TAGS.put(id, "tools");
		EXPECTED_TAGS.put(31032, "ammo-components");
		for (int id : new int[]{1793, 6014, 5418}) EXPECTED_TAGS.put(id, "produce");
		EXPECTED_TAGS.put(6059, "seeds");
		for (int id : new int[]{1917, 29277, 7054, 7056}) EXPECTED_TAGS.put(id, "food");
		for (int id : new int[]{2130, 19653, 1987, 32861}) EXPECTED_TAGS.put(id, "raw-resources");
		for (int id : new int[]{33718, 21177, 21183}) EXPECTED_TAGS.put(id, "gear");
		// The Twilight's Promise quetzal feed is a quest copy, not a whistle charge.
		EXPECTED_TAGS.put(28975, "cleanup");
		// Yew roots really are an antidote++ secondary; the Blood Moon Rises key halves are quest items.
		EXPECTED_TAGS.put(6049, "secondaries");
		EXPECTED_TAGS.put(33781, "cleanup");
		EXPECTED_TAGS.put(33782, "cleanup");
		// Counterexamples: swamp tar is the Herblore secondary, the immature tecu salamander has no use,
		// and a tarnished battleaxe must be polished before it is a weapon.
		EXPECTED_TAGS.put(1939, "secondaries");
		EXPECTED_TAGS.put(28831, "cleanup");
		EXPECTED_TAGS.put(33683, "raw-resources");
	}

	/** Mithril and Adamant battleaxe are on the literal Fixed Alch list. */
	private static final Set<Integer> FIXED_ALCH = new HashSet<>(Arrays.asList(1369, 1371));

	private final BankPreset preset;

	@Parameterized.Parameters(name = "{0}")
	public static Collection<Object[]> presets()
	{
		return Arrays.asList(new Object[]{BankPresets.IRONMAN}, new Object[]{BankPresets.MAIN});
	}

	public BankReviewMisclassificationTest(BankPreset preset)
	{
		this.preset = preset;
	}

	@Test
	public void swappingAToolToTheOffHandKeepsItsPlacement()
	{
		// Main-hand and off-hand variants, the only "(off-hand)" tools on the OSRS Wiki.
		int[][] pairs = {{25644, 29775}, {20720, 29777}, {24880, 29774}};
		for (int[] pair : pairs)
		{
			assertEquals("Off-hand " + pair[1], tagOfOnlyItem(pair[0]), tagOfOnlyItem(pair[1]));
		}
	}

	@Test public void slayerBraceletsKeepTheirEffectWhenBetterGlovesAreOwned()
	{
		List<BankItemSnapshot> bank = new ArrayList<>();
		for (int id : new int[]{21177,21183,7462,22981})
			bank.add(new BankItemSnapshot(id,25,bank.size(),false));
		BankOrganizationPreview preview = PreviewFixtureBuilder.build(new BankSnapshot(bank),
			CompositeItemCatalog.DEFAULT, preset,
			id -> Optional.of(new GearStats(GearSlot.HANDS,0,0,0,0,0,id == 21177 || id == 21183 ? 0 : 10,0,0,0)),
			id -> 20000, CategoryOverrideSource.NONE, BankLayoutPlan.defaultFor(preset),
			BankLayoutOptions.defaultFor(preset).withAlchMode(AlchMode.FLEXIBLE));
		for (BankPreviewItem item : preview.getPlannedItems())
			if (item.getItemId() == 21177 || item.getItemId() == 21183)
				assertEquals("gear", item.getLayoutTagKey());
	}

	@Test
	public void divineRunePouchesLandWithTheRunePouch()
	{
		assertEquals(tagOfOnlyItem(12791), tagOfOnlyItem(27281));
		assertEquals(tagOfOnlyItem(24416), tagOfOnlyItem(27509));
	}

	private String tagOfOnlyItem(int id)
	{
		BankOrganizationPreview preview = PreviewFixtureBuilder.build(
			new BankSnapshot(Collections.singletonList(new BankItemSnapshot(id, 1, 0))), CompositeItemCatalog.DEFAULT,
			preset, GearStatsSource.NONE, ItemValueSource.NONE, CategoryOverrideSource.NONE,
			BankLayoutPlan.defaultFor(preset), BankLayoutOptions.defaultFor(preset));
		return preview.getPlannedItems().get(0).getLayoutTagKey();
	}

	@Test
	public void reviewedItemsAndPlaceholdersLandInTheirTagInEveryAlchMode()
	{
		BankLayoutPlan plan = BankLayoutPlan.defaultFor(preset);
		for (AlchMode mode : AlchMode.values()) for (int quantity : new int[]{1, 0})
		{
			List<BankItemSnapshot> items = new ArrayList<>();
			for (int id : EXPECTED_TAGS.keySet()) items.add(new BankItemSnapshot(id, quantity, items.size(), quantity == 0));
			BankOrganizationPreview preview = PreviewFixtureBuilder.build(new BankSnapshot(items),
				CompositeItemCatalog.DEFAULT, preset, GearStatsSource.NONE, ItemValueSource.NONE,
				CategoryOverrideSource.NONE, plan, BankLayoutOptions.defaultFor(preset).withAlchMode(mode));
			EXPECTED_TAGS.forEach((id, tag) ->
			{
				BankPreviewItem item = preview.getPlannedItems().stream().filter(i -> i.getItemId() == id)
					.findFirst().orElseThrow(() -> new AssertionError("Missing item " + id));
				String expected = mode == AlchMode.FIXED && FIXED_ALCH.contains(id) ? "alch" : tag;
				assertEquals(mode + " " + item.getDisplayName() + " (" + id + ")", expected, item.getLayoutTagKey());
			});
		}
	}
}

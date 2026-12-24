package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;

import com.pkoka5.ironmanbankarchitect.bank.*;
import com.pkoka5.ironmanbankarchitect.catalog.*;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.Test;

/**
 * The elemental amulets (2 September 2026) share Amulet of magic's stats and add +2 max hit to elemental spells.
 * IDs from RuneLite gameval ItemID and the item Wiki infoboxes.
 */
public class ElementalAmuletTest
{
	private static final int MAGIC = 1727, MAGIC_T = 10366, POWER = 1731, GLORY = 1712, FURY = 6585, OCCULT = 12002;
	private static final int AIR = 34407, WATER = 34413, EARTH = 34419, FIRE = 34425, ELEMENTAL = 34428;
	/** Neck in PrimaryGearSelector slot numbering. */
	private static final int NECK_SLOT = 4;
	private static final int[] SINGLE = {AIR, WATER, EARTH, FIRE};
	private static final Object[][] FACTS = {
		{AIR, "Amulet of air", ItemCategory.GEAR, "neck"},
		{WATER, "Amulet of water", ItemCategory.GEAR, "neck"},
		{EARTH, "Amulet of earth", ItemCategory.GEAR, "neck"},
		{FIRE, "Amulet of fire", ItemCategory.GEAR, "neck"},
		{ELEMENTAL, "Elemental amulet", ItemCategory.GEAR, "neck"},
		{34404, "Air diamond", ItemCategory.UNIQUE, "equipment-upgrade"},
		{34410, "Water sapphire", ItemCategory.UNIQUE, "equipment-upgrade"},
		{34416, "Earth emerald", ItemCategory.UNIQUE, "equipment-upgrade"},
		{34422, "Fire ruby", ItemCategory.UNIQUE, "equipment-upgrade"}
	};
	/** Wiki bonuses. */
	private static final Map<Integer,GearStats> STATS = new HashMap<>();
	static
	{
		for (int id : new int[] {MAGIC, MAGIC_T, AIR, WATER, EARTH, FIRE, ELEMENTAL})
			STATS.put(id, new GearStats(GearSlot.NECK,0,0,0,10,0,0,0,0,0,0,0,0,0,0,0));
		STATS.put(POWER, new GearStats(GearSlot.NECK,6,6,6,6,6,6,0,1,6,6,6,6,6,0,0));
		STATS.put(GLORY, new GearStats(GearSlot.NECK,10,10,10,10,10,6,0,3,3,3,3,3,3,0,0));
		STATS.put(FURY, new GearStats(GearSlot.NECK,10,10,10,10,10,8,0,5,15,15,15,15,15,0,0));
		STATS.put(OCCULT, new GearStats(GearSlot.NECK,0,0,0,12,0,0,0,2,0,0,0,0,0,50,0));
	}

	@Test
	public void amuletsAndTheirGemsAreKnownItems()
	{
		for (Object[] fact : FACTS)
		{
			CatalogItem item = CompositeItemCatalog.DEFAULT.describeOrUnknown((int) fact[0]);
			assertEquals("Name " + fact[0], fact[1], item.getDisplayName());
			assertEquals("Category " + fact[0], fact[2], item.getCategory());
			assertEquals("Subcategory " + fact[0], fact[3], item.getSubcategory());
		}
	}

	@Test
	public void elementalAmuletBeatsItsComponentsAndTheAmuletOfMagicWithOrWithoutStats()
	{
		for (GearStatsSource source : Arrays.asList(source(), GearStatsSource.NONE))
		{
			assertEquals(ELEMENTAL, magicNeck(source, MAGIC, MAGIC_T, AIR, WATER, EARTH, FIRE, ELEMENTAL));
			for (int single : SINGLE)
			{
				assertEquals(ELEMENTAL, magicNeck(source, single, ELEMENTAL));
				assertEquals(single, magicNeck(source, MAGIC, MAGIC_T, single));
			}
		}
	}

	/** Spell effects are not added to raw stats, so better raw stats still win. */
	@Test
	public void rawStatUpgradesStillWinTheMagicNeckSlot()
	{
		for (GearStatsSource source : Arrays.asList(source(), GearStatsSource.NONE))
		{
			for (int better : new int[] {GLORY, OCCULT})
				assertEquals(Arrays.asList(better, ELEMENTAL, FIRE), neckOrder(source, FIRE, ELEMENTAL, better));
			assertEquals(Arrays.asList(ELEMENTAL, FIRE, POWER), neckOrder(source, POWER, FIRE, ELEMENTAL));
			// A single glory is shared with Melee, which owns it first and leaves the Magic slot open.
			assertEquals(ELEMENTAL, magicNeck(source, GLORY, MAGIC, ELEMENTAL));
			assertEquals(OCCULT, magicNeck(source, OCCULT, MAGIC, ELEMENTAL));
		}
	}

	/** The max hit effect is not in the stats, so a stack must not look replaceable by a fury or occult. */
	@Test
	public void spareAmuletsNeverBecomeFlexibleAlchStock()
	{
		for (BankPreset preset : Arrays.asList(BankPresets.IRONMAN, BankPresets.MAIN))
			for (int quantity : new int[] {2, 25})
			{
				List<BankItemSnapshot> bank = new ArrayList<>();
				for (int id : new int[] {GLORY, FURY, OCCULT}) bank.add(new BankItemSnapshot(id,1,bank.size(),false));
				for (Object[] fact : FACTS) bank.add(new BankItemSnapshot((int) fact[0],quantity,bank.size(),false));
				BankOrganizationPreview preview = PreviewFixtureBuilder.build(new BankSnapshot(bank),CompositeItemCatalog.DEFAULT,
					preset,source(),id -> 12600,CategoryOverrideSource.NONE,BankLayoutPlan.defaultFor(preset),
					BankLayoutOptions.defaultFor(preset).withAlchMode(AlchMode.FLEXIBLE));
				for (BankPreviewItem item : preview.getPlannedItems())
					assertNotEquals(item.getDisplayName() + " x" + quantity,"alch",item.getLayoutTagKey());
			}
	}

	private static GearStatsSource source() { return id -> Optional.ofNullable(STATS.get(id)); }

	private static List<BankPreviewItem> items(int... ids)
	{
		return Arrays.stream(ids).mapToObj(id -> new BankPreviewItem(CompositeItemCatalog.DEFAULT.describeOrUnknown(id),1))
			.collect(Collectors.toList());
	}

	/** The item in the Magic column of the setup rows. */
	private static int magicNeck(GearStatsSource source, int... ids)
	{
		GearItemSorter.GearLayout layout = GearItemSorter.plan(items(ids),source);
		Map<Integer,Integer> targets = GearItemSorter.setupTargets(layout,1000);
		return layout.getSetupRows().stream().map(BankPreviewItem::getItemId)
			.filter(id -> targets.get(id) % GearItemSorter.GRID_COLUMNS == GearStyle.MAGIC.ordinal()).findFirst().orElse(-1);
	}

	private static List<Integer> neckOrder(GearStatsSource source, int... ids)
	{
		List<BankPreviewItem> items = items(ids);
		PrimaryGearSelector.sort(GearStyle.MAGIC,NECK_SLOT,items,source,
			Comparator.comparingInt(item -> -GearItemSorter.score(item,source)));
		return items.stream().map(BankPreviewItem::getItemId).collect(Collectors.toList());
	}
}

package com.pkoka5.ironmanbankarchitect.organize;

import com.pkoka5.ironmanbankarchitect.catalog.*;
import com.pkoka5.ironmanbankarchitect.organize.layout.ItemSetCatalog;
import com.pkoka5.ironmanbankarchitect.organize.layout.AchievementDiarySemanticRuleSet;
import java.util.*;
import net.runelite.api.gameval.ItemID;

public final class PresetCategoryMapper
{
	private static final Set<Integer> IRONMAN_RESOURCE_IDS = Set.of(7936, 24704, 32083, 32085);
	private static final Set<Integer> IRONMAN_TOOL_IDS = Set.of(
		5509, 5510, 5511, 5512, 5513, 5514, 5515, 26784, 26786, 5521, 19634, 13392, 25781);
	private static final Set<Integer> IRONMAN_REVIEWED_LOOT_IDS = Set.of(
		ItemID.TOME_OF_FIRE_UNCHARGED,
		ItemID.TOME_OF_WATER_UNCHARGED,
		ItemID.TOME_OF_EARTH_UNCHARGED);
	private static final Set<Integer> IRONMAN_REVIEWED_CLEANUP_IDS = Set.of(762, 1588);

	private PresetCategoryMapper()
	{
	}

	public static BankCategory map(BankPreset preset, CatalogItem item)
	{
		return map(preset, item, true);
	}

	/**
	 * Maps with the player's choice about the Frequently Used gathering: when
	 * off, nothing is hoisted to the quick-access main tab and every item
	 * files with its own category.
	 */
	public static BankCategory map(BankPreset preset, CatalogItem item, boolean gatherFrequentlyUsed)
	{
		return preset.getCategory(preset.getType() == BankPresetType.MAIN
			? mapMain(item) : mapIronman(item, gatherFrequentlyUsed));
	}

	private static String mapIronman(CatalogItem item,
		boolean gatherFrequentlyUsed)
	{
		int id = item.getItemId();
		if (id == ItemID.DRAGONFIRE_VISAGE || id == ItemID.WYVERN_VISAGE
			|| id == ItemID.SKELETAL_VISAGE) return "combat-gear";
		if (IRONMAN_RESOURCE_IDS.contains(id)) return "resources";
		if (IRONMAN_TOOL_IDS.contains(id)) return "skilling-tools";
		if (IRONMAN_REVIEWED_LOOT_IDS.contains(id)) return "slayer-boss-loot";
		if (IRONMAN_REVIEWED_CLEANUP_IDS.contains(id)) return "storage-cleanup";
		// Frog token redeems cosmetic clothing; spendable activity currencies use Currency.
		if (id == 6183) return "clues-cosmetics";
		if (gatherFrequentlyUsed && IronmanMainTabPolicy.belongsOnMain(item)) return "currency-utilities";
		String setDomain = ItemSetCatalog.domainOf(id).orElse("");
		if ("gear".equals(setDomain))
		{
			return "combat-gear";
		}
		if ("tools".equals(setDomain))
		{
			return "skilling-tools";
		}
		if ("cosmetics".equals(setDomain))
		{
			return "clues-cosmetics";
		}
		if ("runecrafting-focus".equals(item.getSubcategory()))
		{
			return "skilling-tools";
		}
		if (isPartialPotionDose(item))
		{
			return "herblore";
		}
		switch (item.getCategory())
		{
			case CURRENCY:
			case RUNE:
			case TELEPORT: return "currency-utilities";
			case GEAR: return "combat-gear";
			case POTION: return "potions-food";
			case HERBLORE: return "herblore";
			case FARMING:
				return "herb-seed".equals(item.getSubcategory()) ? "herblore" : "seeds-farming";
			case TOOL: return "skilling-tools";
			case SKILLING: return "resources";
			case UNIQUE: return "slayer-boss-loot";
			case CLUE: return "clues-cosmetics";
			default: return "storage-cleanup";
		}
	}

	private static boolean isPartialPotionDose(CatalogItem item)
	{
		return ResourceItemSortMetadataCatalog.INSTANCE.findById(item.getItemId())
			.filter(metadata -> metadata.getVariantKind()
				== ItemSortMetadata.VariantKind.DOSE)
			.map(metadata -> metadata.getVariantValue() >= 1 && metadata.getVariantValue() <= 3)
			.orElseGet(() -> item.getCategory() == ItemCategory.POTION
				&& (item.getSubcategory().matches("(?:potion-)?dose-[123]")));
	}

	private static String mapMain(CatalogItem item)
	{
		int id = item.getItemId();
		if (isMainDiaryReward(item) || id == 9084) return "currency-utilities";
		if (id == 27641 || id == 22324 || id == 25734
			|| IRONMAN_REVIEWED_LOOT_IDS.contains(id)) return "combat-gear";
		if (isPartialPotionDose(item)) return "potions-food";
		return mapIronman(item, false);
	}

	/** Regional reward tiers and the completion cape; excludes quest props and the cosmetic hood. */
	static boolean isMainDiaryReward(CatalogItem item)
	{
		return item.getItemId() == 19476 || item.getItemId() == 13069
			|| AchievementDiarySemanticRuleSet.isDiaryReward(item.getDisplayName())
				&& item.getDisplayName().matches(".* [1-4]");
	}

	static String originalMainDiaryTag(CatalogItem item)
	{
		return BankTags.tagFor(mapIronman(item, false), item.getSubcategory()).getKey();
	}

}

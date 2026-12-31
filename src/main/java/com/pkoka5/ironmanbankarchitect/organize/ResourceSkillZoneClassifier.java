package com.pkoka5.ironmanbankarchitect.organize;

import static com.pkoka5.ironmanbankarchitect.organize.ResourceItemSorter.*;
import static com.pkoka5.ironmanbankarchitect.organize.ResourceSkillZone.*;
import static com.pkoka5.ironmanbankarchitect.util.NameMatching.*;
import com.pkoka5.ironmanbankarchitect.catalog.*;

/**
 * Assigns every bank item exactly one primary {@link ResourceSkillZone}.
 *
	 * <p>Curated metadata families decide first ({@code metal.*}, {@code wood.*}, {@code gem.*},
	 * {@code fletching.*});
 * narrow subcategory facts and the existing complete-suffix/token name rules follow. Secondary
 * skill use never moves an item: logs and planks stay Woodcutting, bars stay Mining/Smithing,
 * gems and glass stay Crafting, arrow and bow components stay Fletching, and nails stay
 * Construction. Bow and crossbow strings are exact Fletching components and are claimed before
 * the generic textile rule.</p>
 */
final class ResourceSkillZoneClassifier
{
	private ResourceSkillZoneClassifier()
	{
	}

	static ResourceSkillZone classify(BankPreviewItem item)
	{
		if (isSawmillCoupon(item)) return WOODCUTTING;
		if (item.getItemId() == 7936 || item.getItemId() == 24704) return OTHER_RESOURCE;
		String family = ResourceItemSortMetadataCatalog.INSTANCE.findById(item.getItemId())
			.map(ItemSortMetadata::getFamilyKey).orElse("");
		if (family.startsWith("metal.")) return MINING_SMITHING;
		if (family.startsWith("wood.")) return WOODCUTTING;
		if (family.startsWith("gem.")) return CRAFTING;
		if (family.startsWith("fletching.")) return FLETCHING;

		String name = item.normalizedName();
		String subcategory = item.normalizedSubcategory();
		if (isMiningResource(name)) return MINING_SMITHING;
		if (isFishingResource(name)) return FISHING_COOKING;
		if (isHunterResource(name, subcategory)) return HUNTER;
		if (isSailingResource(name)) return SAILING;
		if (subcategory.contains("ammo-component") || isExactFletchingString(name)) return FLETCHING;
		if (subcategory.contains("construction") || isConstructionMaterial(name)) return CONSTRUCTION;
		if (containsAny(subcategory, "gem", "jewellery", "glass-material", "crafting-material", "textile"))
			return CRAFTING;
		if (isMetal(name)) return MINING_SMITHING;
		if (isWood(name)) return WOODCUTTING;
		if (containsAny(name, "hide", "leather") || name.endsWith(" fur")
			|| isGem(name)
			|| isGlassMaterial(name, subcategory)
			|| isTextile(name, subcategory))
		{
			return CRAFTING;
		}
		if (subcategory.contains("prayer") || containsWord(name, "bone")
			|| containsWord(name, "bones")
			|| containsWord(name, "remains")
			|| name.equals("ashes")
			|| (!name.equals("volcanic ash") && (name.endsWith(" ash") || name.endsWith(" ashes"))))
		{
			return PRAYER;
		}
		if (subcategory.contains("raw-food") || subcategory.contains("cooking")
			|| name.startsWith("raw ") || name.startsWith("leaping "))
		{
			return FISHING_COOKING;
		}
		return OTHER_RESOURCE;
	}

	private static boolean isExactFletchingString(String name)
	{
		return name.equals("bow string") || name.equals("crossbow string");
	}
}

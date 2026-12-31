package com.pkoka5.ironmanbankarchitect.organize;

import static com.pkoka5.ironmanbankarchitect.util.NameMatching.containsAny;
import static com.pkoka5.ironmanbankarchitect.util.NameMatching.numericSuffix;
import com.pkoka5.ironmanbankarchitect.catalog.*;
import java.util.*;


final class SupplyItemSorter
{
	private SupplyItemSorter()
	{
	}

	static List<BankPreviewItem> sort(List<BankPreviewItem> items)
	{
		return sort(items, ResourceItemSortMetadataCatalog.INSTANCE);
	}

	static List<BankPreviewItem> sort(List<BankPreviewItem> items, ItemSortMetadataCatalog metadataCatalog)
	{
		return sort(items, metadataCatalog, PotionDoseOrder.GRAB_AREA);
	}

	static List<BankPreviewItem> sort(List<BankPreviewItem> items,
		ItemSortMetadataCatalog metadataCatalog, PotionDoseOrder doseOrder)
	{
		List<Supply> supplies = supplies(items, metadataCatalog);
		Map<String, Integer> doses = doseOrder == PotionDoseOrder.BY_FAMILY
			? doseMasks(supplies) : Collections.emptyMap();
		supplies.sort(Comparator
			.comparingInt((Supply supply) -> doseOrder == PotionDoseOrder.BY_FAMILY ? supply.familyRole() : supply.role)
			.thenComparing(supply -> !supply.complete(doses))
			.thenComparing(supply -> supply.role == 0 && !supply.dose)
			.thenComparing(supply -> supply.role == 30 && !supply.food)
			.thenComparingInt(supply -> supply.food ? -supply.metadata.getImmediateHealMax() : 0)
			.thenComparingInt(supply -> supply.food ? -supply.metadata.getImmediateHealMin() : 0)
			.thenComparingInt(Supply::foodRank)
			.thenComparing(Supply::familyName)
			.thenComparing(supply -> supply.metadata != null
				&& supply.metadata.getAreaRestriction() != ItemSortMetadata.AreaRestriction.NONE)
			.thenComparingInt(Supply::variantRank)
			.thenComparing(supply -> supply.item, PresetItemSorter.BY_NAME));
		List<BankPreviewItem> sorted = new ArrayList<>(items.size());
		for (Supply supply : supplies) sorted.add(supply.item);
		return sorted;
	}

	/** Finish an odd complete-family row with real singles, keeping incomplete doses below it. */
	static List<BankPreviewItem> finishCompleteRows(List<BankPreviewItem> items)
	{
		List<Supply> supplies = supplies(items, ResourceItemSortMetadataCatalog.INSTANCE);
		Map<String, Integer> doses = doseMasks(supplies);
		int end = 0;
		while (end < supplies.size() && supplies.get(end).complete(doses)) end++;
		List<Supply> rest = supplies.subList(end, supplies.size());
		if (end % 8 != 4 || rest.stream().anyMatch(s -> s.complete(doses))
			|| rest.stream().noneMatch(s -> s.dose)) return items;
		List<BankPreviewItem> fillers = new ArrayList<>();
		for (Supply supply : rest)
		{
			BankPreviewItem item = supply.item;
			int role = supply.familyRole();
			if (role != 0 && role != 20 && item.physicalBankSlots().size() == 1 && !supply.hasVariant())
			{
				fillers.add(item);
				if (fillers.size() == 4) break;
			}
		}
		if (fillers.size() != 4) return items;
		List<BankPreviewItem> result = new ArrayList<>(items);
		result.removeAll(fillers);
		result.addAll(end, fillers);
		return result;
	}

	private static List<Supply> supplies(List<BankPreviewItem> items, ItemSortMetadataCatalog catalog)
	{
		List<Supply> result = new ArrayList<>(items.size());
		for (BankPreviewItem item : items) result.add(new Supply(item, catalog));
		return result;
	}

	private static Map<String, Integer> doseMasks(List<Supply> supplies)
	{
		Map<String, Integer> doses = new HashMap<>();
		for (Supply supply : supplies)
		{
			if (!supply.dose) continue;
			int value = supply.metadata.getVariantValue();
			if (value >= 1 && value <= 4)
				doses.merge(supply.doseKey(), 1 << (value - 1), (left, right) -> left | right);
		}
		return doses;
	}

	private static final class Supply
	{
		final BankPreviewItem item;
		final ItemSortMetadata metadata;
		final String name, subcategory;
		final boolean food, dose;
		final int role;

		Supply(BankPreviewItem item, ItemSortMetadataCatalog catalog)
		{
			this.item = item;
			metadata = catalog.findById(item.getItemId()).orElse(null);
			name = item.normalizedName();
			subcategory = item.normalizedSubcategory();
			food = metadata != null && metadata.isFood();
			dose = metadata != null && !food && metadata.getVariantKind() == ItemSortMetadata.VariantKind.DOSE;
			role = roleRank();
		}

		String doseKey()
		{
			return metadata.getFamilyKey() + ":" + metadata.getAreaRestriction();
		}

		boolean complete(Map<String, Integer> doses)
		{
			return dose && doses.getOrDefault(doseKey(), 0) == 15;
		}

		int familyRole()
		{
			return subcategory.startsWith("potion-dose-") || subcategory.startsWith("dose-") ? 0 : role;
		}

		int roleRank()
		{
			if (dose || subcategory.equals("potion-dose-4") || subcategory.equals("dose-4")) return 0;
			if (subcategory.contains("pvm-utility")) return 10;
			if (food || subcategory.contains("food") || containsAny(name, ClassificationNames.group(67))) return 30;
			if (subcategory.contains("drink")) return 40;
			if (subcategory.contains("potion") || name.contains(" mix")) return 20;
			return 50;
		}

		int foodRank()
		{
			if (!food) return Integer.MAX_VALUE;
			switch (metadata.getFoodRole())
			{
				case STANDARD: return 0;
				case COMBO: return 1;
				case DELAYED: return 2;
				case MULTI_BITE: return 3;
				default: return Integer.MAX_VALUE;
			}
		}

		String familyName()
		{
			if (metadata != null) return metadata.getFamilyKey();
			String family = name.startsWith("half a ") ? name.substring(7) : name;
			if (family.startsWith("1/2 ")) family = family.substring(4);
			return family.replaceFirst("\\s*\\([1-4]\\)$", "");
		}

		boolean hasVariant()
		{
			return metadata != null && metadata.getVariantKind() != ItemSortMetadata.VariantKind.NONE;
		}

		int variantRank()
		{
			if (hasVariant()) return -metadata.getVariantValue();
			if (name.startsWith("half a ") || name.startsWith("1/2 ")) return 1;
			return 10 - numericSuffix(name, 10);
		}
	}
}

package com.pkoka5.ironmanbankarchitect.organize;

import static com.pkoka5.ironmanbankarchitect.util.NameMatching.normalized;
import static com.pkoka5.ironmanbankarchitect.util.TextValidation.requireText;

import com.pkoka5.ironmanbankarchitect.catalog.*;
import java.util.*;
import java.util.List;



public final class BankPreviewItem
{
	private static final BankPreviewItem BLANK = new BankPreviewItem(-1, "Empty slot", 1);

	private final int itemId;
	private final String displayName;
	private final int quantity;
	private final ItemCategory itemCategory;
	private final String subcategory;
	private final Set<String> tags;
	private final boolean placeholder;
	private final List<Integer> physicalSlotQuantities;
	private final String layoutTagKey;
	private final int blueprintOccurrence;
	private final String placementReason;

	String normalizedName() { return normalized(displayName); }
	String normalizedSubcategory() { return normalized(subcategory); }

	public BankPreviewItem(int itemId, String displayName, int quantity)
	{
		this(itemId, displayName, quantity, ItemCategory.UNKNOWN, "unknown", Collections.emptySet(), false,
			Collections.singletonList(quantity), null, -1, "");
	}

	public BankPreviewItem(CatalogItem catalogItem, int quantity)
	{
		this(catalogItem, quantity, false);
	}

	public BankPreviewItem(CatalogItem catalogItem, int quantity, boolean placeholder)
	{
		this(catalogItem, quantity, placeholder, Collections.singletonList(quantity));
	}

	public BankPreviewItem(CatalogItem catalogItem, int quantity, boolean placeholder,
		List<Integer> physicalSlotQuantities)
	{
		this(catalogItem.getItemId(), catalogItem.getDisplayName(), quantity, catalogItem.getCategory(),
			catalogItem.getSubcategory(), catalogItem.getTags(), placeholder, physicalSlotQuantities, null, -1, "");
	}

	private BankPreviewItem(int itemId, String displayName, int quantity, ItemCategory itemCategory,
		String subcategory, Set<String> tags, boolean placeholder, List<Integer> physicalSlotQuantities,
		String layoutTagKey, int blueprintOccurrence, String placementReason)
	{
		if (quantity < 0 || (quantity == 0 && !placeholder))
		{
			throw new IllegalArgumentException("quantity must be positive unless the item is a placeholder");
		}

		this.itemId = itemId;
		this.displayName = requireText(displayName, "displayName");
		this.quantity = quantity;
		this.itemCategory = Objects.requireNonNull(itemCategory, "itemCategory");
		this.subcategory = requireText(subcategory, "subcategory");
		this.tags = tags == null || tags.isEmpty()
			? Collections.emptySet()
			: Collections.unmodifiableSet(new LinkedHashSet<>(tags));
		this.placeholder = placeholder;
		this.layoutTagKey = layoutTagKey;
		this.blueprintOccurrence = blueprintOccurrence;
		this.placementReason = Objects.requireNonNull(placementReason, "placementReason");
		this.physicalSlotQuantities = Collections.unmodifiableList(
			new ArrayList<>(Objects.requireNonNull(physicalSlotQuantities,
				"physicalSlotQuantities")));
		if (this.physicalSlotQuantities.isEmpty())
		{
			throw new IllegalArgumentException("physicalSlotQuantities must not be empty");
		}
		int physicalQuantity = 0;
		for (int slotQuantity : this.physicalSlotQuantities)
		{
			if (slotQuantity < 0)
			{
				throw new IllegalArgumentException("physical slot quantities must not be negative");
			}
			physicalQuantity += slotQuantity;
		}
		if (physicalQuantity != quantity)
		{
			throw new IllegalArgumentException("physical slot quantities must sum to quantity");
		}
	}

	public static BankPreviewItem blank()
	{
		return BLANK;
	}

	public boolean isBlank()
	{
		return itemId < 0;
	}

	public int getItemId()
	{
		return itemId;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	public int getQuantity()
	{
		return quantity;
	}

	public ItemCategory getItemCategory()
	{
		return itemCategory;
	}

	public String getSubcategory()
	{
		return subcategory;
	}

	public boolean hasTag(String tag)
	{
		return tags.contains(tag);
	}

	public Set<String> getUsageTags()
	{
		return tags;
	}

	public boolean isPlaceholder()
	{
		return placeholder;
	}

	/** Effective planner tag, separate from the item's original catalogue metadata. */
	public String getLayoutTagKey()
	{
		return layoutTagKey;
	}

	public BankPreviewItem withLayoutTag(String tagKey)
	{
		if (tagKey != null) BankTags.byKey(tagKey);
		return new BankPreviewItem(itemId, displayName, quantity, itemCategory, subcategory,
			tags, placeholder, physicalSlotQuantities, tagKey, blueprintOccurrence, placementReason);
	}

	public int getBlueprintOccurrence() { return blueprintOccurrence; }

	public BankPreviewItem withBlueprintOccurrence(int occurrence)
	{
		return new BankPreviewItem(itemId, displayName, quantity, itemCategory, subcategory,
			tags, placeholder, physicalSlotQuantities, layoutTagKey, occurrence, placementReason);
	}

	public String getPlacementReason() { return placementReason; }

	public BankPreviewItem withPlacementReason(String reason)
	{
		return new BankPreviewItem(itemId, displayName, quantity, itemCategory, subcategory,
			tags, placeholder, physicalSlotQuantities, layoutTagKey, blueprintOccurrence, reason);
	}

	int physicalBankSlotCount()
	{
		return physicalSlotQuantities.size();
	}

	/** Expands one logically classified item into its physical bank entries. */
	List<BankPreviewItem> physicalBankSlots()
	{
		if (physicalSlotQuantities.size() == 1)
		{
			return Collections.singletonList(this);
		}
		List<BankPreviewItem> slots = new ArrayList<>(physicalSlotQuantities.size());
		for (int slotQuantity : physicalSlotQuantities)
		{
			slots.add(new BankPreviewItem(itemId, displayName, slotQuantity, itemCategory,
				subcategory, tags, slotQuantity == 0, Collections.singletonList(slotQuantity), layoutTagKey, -1, placementReason));
		}
		return slots;
	}

	public String toCompactLabel()
	{
		if (placeholder)
		{
			return displayName + " (placeholder)";
		}
		return quantity > 1 ? displayName + " x" + quantity : displayName;
	}

}

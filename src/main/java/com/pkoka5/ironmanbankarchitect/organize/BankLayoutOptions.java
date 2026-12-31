package com.pkoka5.ironmanbankarchitect.organize;

import java.util.*;




/** Player preferences not inferred from tag placement: row filling, per-category sorting, gear layout and item/block orders. See BankLayoutStyles for inferred choices. */
public final class BankLayoutOptions
{
	public static final BankLayoutOptions DEFAULTS = new BankLayoutOptions(true, true, true);

	public static BankLayoutOptions defaultFor(BankPreset preset)
	{
		return preset.getType() == BankPresetType.MAIN
			? new BankLayoutOptions(true, false, true, Collections.emptyMap(), GearLayout.GRID_STYLES,
				PotionDoseOrder.BY_FAMILY, RuneOrder.ELEMENTAL, TeleportOrder.ALPHABETICAL, false)
			: DEFAULTS;
	}

	private final boolean fillGearRows;
	private final boolean fillHerbloreRows;
	private final boolean alchPile;
	private AlchMode alchMode = AlchMode.FLEXIBLE;
	private final Map<BankCategorySortMode, TabOrder> tabOrders;
	private final GearLayout gearLayout;
	private final PotionDoseOrder potionDoses;
	private final RuneOrder runeOrder;
	private final TeleportOrder teleportOrder;
	private final boolean gatherFrequentlyUsed;
	private BlockArrangements blockArrangements = BlockArrangements.EMPTY;
	private BlueprintItemOrders itemOrders = BlueprintItemOrders.EMPTY;

	public BankLayoutOptions(boolean fillGearRows, boolean fillHerbloreRows, boolean alchPile)
	{
		this(fillGearRows, fillHerbloreRows, alchPile, Collections.emptyMap());
	}

	public BankLayoutOptions(boolean fillGearRows, boolean fillHerbloreRows, boolean alchPile,
		Map<BankCategorySortMode, TabOrder> tabOrders)
	{
		this(fillGearRows, fillHerbloreRows, alchPile, tabOrders, GearLayout.GRID_STYLES,
			PotionDoseOrder.GRAB_AREA, RuneOrder.ALPHABETICAL, TeleportOrder.ALPHABETICAL);
	}

	public BankLayoutOptions(boolean fillGearRows, boolean fillHerbloreRows, boolean alchPile,
		Map<BankCategorySortMode, TabOrder> tabOrders, GearLayout gearLayout,
		PotionDoseOrder potionDoses, RuneOrder runeOrder, TeleportOrder teleportOrder)
	{
		this(fillGearRows, fillHerbloreRows, alchPile, tabOrders, gearLayout,
			potionDoses, runeOrder, teleportOrder, true);
	}

	public BankLayoutOptions(boolean fillGearRows, boolean fillHerbloreRows, boolean alchPile,
		Map<BankCategorySortMode, TabOrder> tabOrders, GearLayout gearLayout,
		PotionDoseOrder potionDoses, RuneOrder runeOrder, TeleportOrder teleportOrder,
		boolean gatherFrequentlyUsed)
	{
		this.gatherFrequentlyUsed = gatherFrequentlyUsed;
		this.fillGearRows = fillGearRows;
		this.fillHerbloreRows = fillHerbloreRows;
		this.alchPile = alchPile;
		this.tabOrders = tabOrders.isEmpty()
			? Collections.emptyMap()
			: Collections.unmodifiableMap(new EnumMap<>(tabOrders));
		this.gearLayout = Objects.requireNonNull(gearLayout, "gearLayout");
		this.potionDoses = Objects.requireNonNull(potionDoses, "potionDoses");
		this.runeOrder = Objects.requireNonNull(runeOrder, "runeOrder");
		this.teleportOrder = Objects.requireNonNull(teleportOrder, "teleportOrder");
	}

	/** Sidebar choices retain profile-specific settings and the shared utility order. */
	public BankLayoutOptions withOrder(BankCategorySortMode mode, TabOrder order)
	{
		Map<BankCategorySortMode, TabOrder> orders = new EnumMap<>(BankCategorySortMode.class);
		orders.putAll(tabOrders);
		orders.put(mode, Objects.requireNonNull(order));
		if (mode == BankCategorySortMode.MAIN)
		{
			orders.put(BankCategorySortMode.TELEPORTS, order);
			orders.put(BankCategorySortMode.CURRENCY, order);
		}
		return copy(alchPile, gearLayout, orders);
	}

	private BankLayoutOptions copy(boolean alch, GearLayout gear, Map<BankCategorySortMode, TabOrder> orders)
	{
		BankLayoutOptions copy = new BankLayoutOptions(fillGearRows, fillHerbloreRows, alch,
			orders, gear, potionDoses, runeOrder, teleportOrder, gatherFrequentlyUsed);
		copy.blockArrangements = blockArrangements;
		copy.itemOrders = itemOrders;
		copy.alchMode = alchMode;
		return copy;
	}

	public BankLayoutOptions withAlchPile(boolean enabled) { return copy(enabled, gearLayout, tabOrders); }
	public BankLayoutOptions withGearLayout(GearLayout gear) { return copy(alchPile, gear, tabOrders); }

	/** The same options with the player's saved block orders attached. */
	public BankLayoutOptions withBlockArrangements(BlockArrangements arrangements)
	{
		BankLayoutOptions copy = copy(alchPile, gearLayout, tabOrders);
		copy.blockArrangements = Objects.requireNonNull(arrangements, "arrangements");
		return copy;
	}

	public AlchMode alchMode() { return alchMode; }

	public BankLayoutOptions withAlchMode(AlchMode mode)
	{
		BankLayoutOptions copy = copy(alchPile, gearLayout, tabOrders);
		copy.alchMode = Objects.requireNonNull(mode, "mode");
		return copy;
	}

	public BankLayoutOptions withItemOrders(BlueprintItemOrders orders)
	{
		BankLayoutOptions copy = copy(alchPile, gearLayout, tabOrders);
		copy.itemOrders = Objects.requireNonNull(orders, "orders");
		return copy;
	}

	public BlueprintItemOrders itemOrders() { return itemOrders; }

	/** The player's saved block orders; empty means every curated order stands. */
	public BlockArrangements blockArrangements()
	{
		return blockArrangements;
	}

	/**
	 * Whether the aligned gear setup rows may be completed with other equipment.
	 *
	 * <p>A bank tab cannot hold an empty slot, so the four combat-style columns
	 * only stay straight if real items fill the rest of each row. On, the grid
	 * holds its shape at the price of an occasional stranger in a row. Off, the
	 * tab is laid out densely and nothing sits anywhere it does not belong; sets
	 * still hold together as columns, since that is a different rule. Only
	 * consulted while the gear order is the packed grid.</p>
	 */
	public boolean fillGearRows()
	{
		return fillGearRows;
	}

	/**
	 * Whether complete eight-cell Herblore recipes lead the compact by-kind
	 * remainder. Off groups the entire tab by kind. The stored key is retained
	 * from the previous row-fill option so existing custom presets still load.
	 */
	public boolean fillHerbloreRows()
	{
		return fillHerbloreRows;
	}

	/**
	 * Whether gear the player has clearly outgrown is gathered for alching.
	 *
	 * <p>Useful while clearing out, and unwanted by a player who keeps a spare
	 * set on purpose. Off, gear stays gear and nothing is moved on the plugin's
	 * opinion of what is worth keeping.</p>
	 */
	public boolean alchPile()
	{
		return alchPile;
	}

	/**
	 * How a category lays its tab out; {@link TabOrder#PACKED} unless the
	 * player chose otherwise for that category.
	 */
	public TabOrder orderFor(BankCategorySortMode mode)
	{
		return tabOrders.getOrDefault(mode, TabOrder.PACKED);
	}

	/** How the combat gear tab is laid out; the best-in-slot matrix by default. */
	public GearLayout gearLayout()
	{
		return gearLayout;
	}

	/**
	 * Whether recurring items - the best owned axe and pickaxe, a hammer,
	 * graceful, rune pouches, diary rewards and the staple utilities - are
	 * gathered onto the Frequently Used tag instead of filing with their own
	 * categories. On by default; off, nothing is hoisted and every tool and
	 * teleport stays where its category puts it.
	 */
	public boolean gatherFrequentlyUsed()
	{
		return gatherFrequentlyUsed;
	}

	/** Where part doses sit on the supplies tab. */
	public PotionDoseOrder potionDoses()
	{
		return potionDoses;
	}

	/** How runes order among themselves. */
	public RuneOrder runeOrder()
	{
		return runeOrder;
	}

	/** How single teleport items order among themselves. */
	public TeleportOrder teleportOrder()
	{
		return teleportOrder;
	}

	private List<?> state()
	{
		return Arrays.asList(fillGearRows, fillHerbloreRows, alchPile, tabOrders, gearLayout,
			potionDoses, runeOrder, teleportOrder, gatherFrequentlyUsed, blockArrangements,
			itemOrders.serialize(), alchMode);
	}

	@Override
	public boolean equals(Object other)
	{
		return other instanceof BankLayoutOptions && state().equals(((BankLayoutOptions) other).state());
	}

	@Override
	public int hashCode() { return state().hashCode(); }
}

package com.pkoka5.ironmanbankarchitect.organize;

import java.util.*;


/** Readable, versioned share codes containing a profile name and tag plan. */
public final class BankLayoutShareCode
{
	/** Marks the text as ours and says which format it is in. */
	public static final String PREFIX = "BAv1";

	private static final String SEPARATOR = "~";
	public static final String EXPORT_LABEL = "Share code: ";
	static final int MAX_NAME_LENGTH = 40;

	private final String name;
	private final String plan;
	private final BankPresetType presetType;
	private final BlueprintItemOrders orders;

	private BankLayoutShareCode(String name, String plan, BankPresetType presetType, BlueprintItemOrders orders)
	{
		this.name = name;
		this.plan = plan;
		this.presetType = presetType;
		this.orders = orders;
	}

	public BankPresetType getPresetType() { return presetType; }

	public Optional<BlueprintItemOrders> getItemOrders() { return Optional.ofNullable(orders); }

	public String getName()
	{
		return name;
	}

	/** The serialized plan, still to be parsed against the preset. */
	public String getPlan()
	{
		return plan;
	}

	public static String encode(String name, BankLayoutPlan plan)
	{
		Objects.requireNonNull(plan, "plan");

		return PREFIX + SEPARATOR + sanitize(name) + SEPARATOR + plan.serialize();
	}

	public static String encode(String name, BankLayoutPlan plan, BankPreset preset)
	{
		return preset.getType() == BankPresetType.IRONMAN ? encode(name, plan)
			: "BAv2~" + preset.getType().name() + "~" + sanitize(name) + "~" + plan.serialize();
	}

	/** Only the full blueprint export includes per-item positions. */
	public static String encode(String name, BankLayoutPlan plan, BankPreset preset, BlueprintItemOrders items)
	{
		String saved = items.isSupported() ? items.serialize() : "";
		return saved.isEmpty() ? encode(name, plan, preset)
			: "BAv3~" + preset.getType() + "~" + sanitize(name) + "~" + plan.serialize() + "~" + saved;
	}

	public static Optional<BankLayoutShareCode> decode(String text)
	{
		if (text == null) return Optional.empty();
		String code = text.trim();
		// Pasting into a single-line input can replace every newline with a space.
		int label = code.indexOf(EXPORT_LABEL + "BAv");
		if (label >= 0 && !code.regionMatches(true, 0, "BAv", 0, 3))
			code = code.substring(label + EXPORT_LABEL.length());
		if (code.length() > 160000) return Optional.empty();

		String[] fields = code.split(SEPARATOR, 3);
		if (fields.length != 3) return Optional.empty();
		String version = fields[0].trim();
		BankPresetType type = BankPresetType.IRONMAN;
		BlueprintItemOrders orders = null;
		String name = fields[1], plan = fields[2].trim();
		if (!PREFIX.equalsIgnoreCase(version))
		{
			boolean exact = "BAv3".equalsIgnoreCase(version);
			if (!exact && !"BAv2".equalsIgnoreCase(version)) return Optional.empty();
			try { type = BankPresetType.valueOf(name.trim()); }
			catch (IllegalArgumentException invalid) { return Optional.empty(); }
			int endName = plan.indexOf(SEPARATOR);
			if (endName < 0) return Optional.empty();
			name = plan.substring(0, endName);
			plan = plan.substring(endName + 1).trim();
			if (exact)
			{
				// Plans can contain ~keep and ~ammo flags. Only the last separator starts the orders.
				int split = plan.lastIndexOf(SEPARATOR);
				if (split <= 0) return Optional.empty();
				String saved = plan.substring(split + 1);
				plan = plan.substring(0, split);
				orders = BlueprintItemOrders.parse(saved);
				// Local recovery skips damaged entries. Imports must round-trip in full.
				if (saved.isEmpty() || !orders.isSupported() || !saved.equals(orders.serialize())
					|| !plan.equals(BankLayoutPlan.parse(BankPresets.forType(type), plan).serialize()))
					return Optional.empty();
			}
		}
		return plan.isEmpty() ? Optional.empty()
			: Optional.of(new BankLayoutShareCode(sanitize(name), plan, type, orders));
	}

	/**
	 * A name fit to store and display: the separator would split the code in the
	 * wrong place, and an unbounded name would push the profile list off the
	 * sidebar. A blank name becomes a usable placeholder rather than nothing.
	 */
	public static String sanitize(String name)
	{
		String cleaned = name == null ? "" : name.replace(SEPARATOR, " ")
			.replace("|", " ").replace("+", " ").replace(";", " ").trim();
		if (cleaned.isEmpty())
		{
			return "Shared layout";
		}

		return cleaned.length() > MAX_NAME_LENGTH
			? cleaned.substring(0, MAX_NAME_LENGTH).trim() : cleaned;
	}
}

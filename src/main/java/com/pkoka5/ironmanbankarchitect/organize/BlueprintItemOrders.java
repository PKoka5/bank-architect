package com.pkoka5.ironmanbankarchitect.organize;

import java.util.*;
import net.runelite.api.gameval.ItemID;

/** Saved physical item order by blueprint tab. Missing entries stay dormant. */
public final class BlueprintItemOrders
{
	public static final BlueprintItemOrders EMPTY = new BlueprintItemOrders(Map.of(), null);
	public static final int BANK_CAPACITY = 1410;
	private final Map<Integer, List<Integer>> orders;
	private final String futureValue;
	private final Map<String, Destination> destinations;

	private BlueprintItemOrders(Map<Integer, List<Integer>> orders, String futureValue)
	{
		this(orders, futureValue, Map.of());
	}

	private BlueprintItemOrders(Map<Integer, List<Integer>> orders, String futureValue,
		Map<String, Destination> destinations)
	{
		Map<Integer, List<Integer>> copy = new LinkedHashMap<>();
		orders.forEach((tab, ids) -> copy.put(tab, List.copyOf(ids)));
		this.orders = Collections.unmodifiableMap(copy);
		this.futureValue = futureValue;
		this.destinations = Collections.unmodifiableMap(new LinkedHashMap<>(destinations));
	}

	public static BlueprintItemOrders parse(String value)
	{
		if (value == null || value.isEmpty()) return EMPTY;
		if (!value.startsWith("v1|") && !value.startsWith("v2|")) return new BlueprintItemOrders(Map.of(), value);
		Map<Integer, List<Integer>> parsed = new LinkedHashMap<>();
		Map<String, Destination> routes = new LinkedHashMap<>();
		for (String entry : value.substring(3).split("\\|"))
		{
			try
			{
				if (entry.startsWith("r:") || value.startsWith("v2|") && entry.startsWith("c:"))
				{
					String[] fields = entry.split(":", -1);
					if (fields.length == 5)
					{
						validateKey(fields[1]);
						routes.put(fields[1], new Destination(Integer.parseInt(fields[2]), fields[3], fields[4], entry.startsWith("c:")));
					}
					continue;
				}
				String[] parts = entry.split(":", 2);
				if (parts.length != 2) continue;
				int tab = Integer.parseInt(parts[0]);
				if (tab < 0 || tab >= BankLayoutPlan.DESTINATION_COUNT) continue;
				List<Integer> ids = new ArrayList<>();
				for (String id : parts[1].split(","))
				{
					int itemId = Integer.parseInt(id);
					if (itemId <= 0 || itemId == ItemID.BANK_FILLER) throw new IllegalArgumentException();
					ids.add(itemId);
				}
				parsed.put(tab, ids);
			}
			catch (IllegalArgumentException damagedEntry)
			{
				// Preserve other valid tabs when one entry is damaged.
			}
		}
		return new BlueprintItemOrders(parsed, null, routes);
	}

	private static String nextKey(Map<Integer,Integer> seen, int id)
	{
		return id + "#" + (seen.merge(id, 1, Integer::sum) - 1);
	}

	private static int routeId(String key) { return Integer.parseInt(key.substring(0, key.indexOf('#'))); }

	public boolean isSupported() { return futureValue == null; }
	public boolean hasTab(int tab) { return orders.containsKey(tab); }
	public boolean isCaptured() { return destinations.values().stream().anyMatch(target -> target.captured); }

	/** Accepts real-item order from the planner, independently of the live bank's tab order. */
	static BlueprintItemOrders fromPreview(BankOrganizationPreview preview)
	{
		Map<Integer, List<Integer>> orders = new LinkedHashMap<>();
		Map<String, Destination> routes = new LinkedHashMap<>();
		Map<Integer, Integer> occurrences = new HashMap<>();
		for (int tab = 0; tab < preview.getCategories().size(); tab++)
		{
			List<Integer> ids = new ArrayList<>();
			for (BankPreviewItem item : preview.getCategories().get(tab).getItems())
			{
				if (item.isBlank()) continue;
				int id = item.getItemId();
				ids.add(id);
				routes.put(nextKey(occurrences, id),
					new Destination(tab, item.getLayoutTagKey(), item.getLayoutTagKey(), true));
			}
			if (!ids.isEmpty()) orders.put(tab, ids);
		}
		BlueprintItemOrders result = new BlueprintItemOrders(orders, null, routes);
		result.requireSnapshot();
		return result;
	}

	/** Accepted snapshots are whole records, unlike the tolerant legacy editor parser. */
	void requireSnapshot()
	{
		Map<Integer, Integer> occurrences = new HashMap<>();
		int count = 0;
		for (int tab = 0; tab < BankLayoutPlan.DESTINATION_COUNT; tab++)
			for (int id : orders.getOrDefault(tab, List.of()))
			{
				Destination target = destinations.get(nextKey(occurrences, id));
				if (id <= 0 || id == ItemID.BANK_FILLER || ++count > BANK_CAPACITY || target == null
					|| !target.captured || target.tab != tab || !target.originalTag.equals(target.tag))
					throw new IllegalArgumentException("Invalid accepted blueprint snapshot");
			}
		if (!isSupported() || destinations.size() != count) throw new IllegalArgumentException("Invalid accepted blueprint routes");
	}

	String reference()
	{
		StringBuilder out = new StringBuilder("v1");
		Map<Integer, Integer> occurrences = new HashMap<>();
		for (int tab = 0; tab < BankLayoutPlan.DESTINATION_COUNT; tab++)
			for (int id : orders.getOrDefault(tab, List.of()))
				out.append('|').append(id).append(':').append(tab).append(':').append(destinations
					.get(nextKey(occurrences, id)).tag);
		return out.toString();
	}

	/** The current bank's physical tabs become the target, without changing item categories. */
	public static BlueprintItemOrders capture(Map<Integer, List<Integer>> physicalTabs,
		BankOrganizationPreview preview, BlueprintItemOrders previous)
	{
		previous = previous.forLiveTools(preview);
		Map<Integer, Deque<BankPreviewItem>> available = new LinkedHashMap<>();
		Map<Integer, Integer> occurrences = new LinkedHashMap<>();
		preview.getCategories().forEach(category -> category.getItems().forEach(item -> {
			if (item.isBlank()) return;
			int ordinal = occurrences.merge(item.getItemId(), 1, Integer::sum) - 1;
			available.computeIfAbsent(item.getItemId(), key -> new ArrayDeque<>())
				.add(item.getBlueprintOccurrence() < 0 ? item.withBlueprintOccurrence(ordinal) : item);
		}));
		BlueprintItemOrders result = EMPTY;
		Map<String, Destination> routes = new LinkedHashMap<>();
		occurrences.clear();
		List<Integer> physicalOrder = new ArrayList<>(physicalTabs.keySet());
		physicalOrder.sort(Comparator.comparingInt(tab -> tab == 0 ? BankLayoutPlan.DESTINATION_COUNT : tab));
		for (int tab : physicalOrder)
		{
			result = result.withTab(tab, physicalTabs.get(tab));
			for (int id : physicalTabs.get(tab))
			{
				Deque<BankPreviewItem> copies = available.get(id);
				if (copies == null || copies.isEmpty()) throw new IllegalArgumentException("Bank contents changed");
				BankPreviewItem item = copies.removeFirst();
				String key = occurrenceKey(item, 0);
				Destination prior = previous.destinations.get(key);
				String original = prior != null && prior.tag.equals(item.getLayoutTagKey())
					? prior.originalTag : item.getLayoutTagKey();
				key = nextKey(occurrences, id);
				routes.put(key, new Destination(tab, original, item.getLayoutTagKey(), true));
			}
		}
		if (available.values().stream().anyMatch(copies -> !copies.isEmpty()))
			throw new IllegalArgumentException("Bank contents changed");
		return result.withDestinations(routes);
	}

	/** Empty order restores automatic placement; existing absent IDs are retained on edits. */
	public BlueprintItemOrders withTab(int tab, List<Integer> visibleOrder)
	{
		if (!isSupported()) throw new IllegalStateException("Blueprint order was saved by a newer version");
		if (tab < 0 || tab >= BankLayoutPlan.DESTINATION_COUNT || visibleOrder.size() > BANK_CAPACITY)
			throw new IllegalArgumentException("Invalid blueprint tab or size");
		Map<Integer, Integer> present = new LinkedHashMap<>();
		for (int id : visibleOrder)
		{
			if (id <= 0 || id == ItemID.BANK_FILLER) throw new IllegalArgumentException("Not a bank item");
			present.merge(id, 1, Integer::sum);
		}
		Map<Integer, List<Integer>> changed = new LinkedHashMap<>(orders);
		if (visibleOrder.isEmpty()) changed.remove(tab);
		else
		{
			List<Integer> merged = new ArrayList<>();
			int next = 0;
			for (int old : orders.getOrDefault(tab, List.of()))
			{
				int remaining = present.getOrDefault(old, 0);
				if (remaining > 0)
				{
					present.put(old, remaining - 1);
					merged.add(visibleOrder.get(next++));
				}
				else merged.add(old);
			}
			merged.addAll(visibleOrder.subList(next, visibleOrder.size()));
			changed.put(tab, merged);
		}
		return new BlueprintItemOrders(changed, null, destinations);
	}

	public Map<String, Destination> destinations() { return destinations; }

	/** An explicit category move supersedes that category's captured bank positions. */
	public BlueprintItemOrders followMovedTags(BankLayoutPlan before, BankLayoutPlan after)
	{
		if (!isCaptured()) return this;
		Map<String, Destination> routes = new LinkedHashMap<>(destinations);
		Map<String, Deque<Integer>> transfers = new HashMap<>();
		destinations.forEach((key, target) -> {
			if (!target.captured) return;
			int tab = after.destinationOf(target.tag);
			if (tab >= 0 && tab != target.tab && tab != before.destinationOf(target.tag))
			{
				routes.put(key, new Destination(tab, target.originalTag, target.tag, true));
				transfers.computeIfAbsent(target.tab + ":" + routeId(key), k -> new ArrayDeque<>()).add(tab);
			}
		});
		if (transfers.isEmpty()) return this;
		// Read only the original sequences. A move into another source tab must not move twice.
		Map<Integer, List<Integer>> moved = new LinkedHashMap<>();
		Map<Integer, List<Integer>> arrivals = new LinkedHashMap<>();
		orders.forEach((from, ids) -> {
			List<Integer> kept = new ArrayList<>();
			for (int id : ids)
			{
				Deque<Integer> targets = transfers.get(from + ":" + id);
				if (targets == null || targets.isEmpty()) kept.add(id);
				else arrivals.computeIfAbsent(targets.remove(), k -> new ArrayList<>()).add(id);
			}
			if (!kept.isEmpty()) moved.put(from, kept);
		});
		arrivals.forEach((tab, ids) -> moved.computeIfAbsent(tab, k -> new ArrayList<>()).addAll(ids));
		return new BlueprintItemOrders(moved, null, routes);
	}

	/** Match a hand swap only when the old form is absent and the new form has no saved record. */
	public BlueprintItemOrders forLiveTools(BankOrganizationPreview preview)
	{
		if (orders.isEmpty() && destinations.isEmpty()) return this;
		Set<Integer> live = new HashSet<>(), saved = new HashSet<>();
		preview.getPlannedItems().forEach(item -> live.add(item.getItemId()));
		orders.values().forEach(saved::addAll);
		destinations.keySet().forEach(key -> saved.add(routeId(key)));
		Map<Integer,Integer> swaps = new HashMap<>();
		for (int[] pair : new int[][]{{25644,29775},{20720,29777},{24880,29774}})
		{
			int from = live.contains(pair[0]) ? pair[1] : pair[0];
			int to = from == pair[0] ? pair[1] : pair[0];
			if (live.contains(to) && !live.contains(from) && saved.contains(from) && !saved.contains(to))
				swaps.put(from, to);
		}
		if (swaps.isEmpty()) return this;
		Map<Integer,List<Integer>> updated = new LinkedHashMap<>();
		orders.forEach((tab, ids) -> {
			List<Integer> row = new ArrayList<>(ids);
			row.replaceAll(id -> swaps.getOrDefault(id, id));
			updated.put(tab, row);
		});
		Map<String,Destination> routes = new LinkedHashMap<>();
		destinations.forEach((key, target) -> {
			Integer replacement = swaps.get(routeId(key));
			routes.put(replacement == null ? key : replacement + key.substring(key.indexOf('#')), target);
		});
		return new BlueprintItemOrders(updated, null, routes);
	}

	/** Remap stored records directly, including absent items and captured routes. */
	public BlueprintItemOrders withDestinationMoved(int from, int to)
	{
		if (!isSupported()) throw new IllegalStateException("Newer blueprint format");
		BankLayoutPlan.destinationAfterMove(0, from, to);
		if (from == to) return this;
		Map<Integer, List<Integer>> moved = new LinkedHashMap<>();
		orders.forEach((tab, ids) -> moved.put(BankLayoutPlan.destinationAfterMove(tab, from, to), ids));
		Map<String, Destination> routes = new LinkedHashMap<>();
		destinations.forEach((key, target) -> routes.put(key,
			new Destination(BankLayoutPlan.destinationAfterMove(target.tab, from, to),
				target.originalTag, target.tag, target.captured)));
		return new BlueprintItemOrders(moved, null, routes);
	}

	/** Whole accepted records use occurrence keys in their new natural tab order. */
	BlueprintItemOrders movedSnapshot(int from, int to)
	{
		requireSnapshot();
		Map<Integer,List<Integer>> moved = new TreeMap<>();
		Map<Integer,List<Destination>> rows = new TreeMap<>();
		Map<Integer,Integer> seen = new HashMap<>();
		for (int tab = 0; tab < BankLayoutPlan.DESTINATION_COUNT; tab++)
			for (int id : orders.getOrDefault(tab, List.of()))
			{
				int target = BankLayoutPlan.destinationAfterMove(tab, from, to);
				moved.computeIfAbsent(target, ignored -> new ArrayList<>()).add(id);
				rows.computeIfAbsent(target, ignored -> new ArrayList<>()).add(
					destinations.get(nextKey(seen, id)));
			}
		seen.clear();
		Map<String,Destination> routes = new LinkedHashMap<>();
		moved.forEach((tab, ids) -> {
			for (int i = 0; i < ids.size(); i++) {
				int id = ids.get(i); String tag = rows.get(tab).get(i).tag;
				routes.put(nextKey(seen, id), new Destination(tab,tag,tag,true));
			}
		});
		return new BlueprintItemOrders(moved,null,routes);
	}

	public BlueprintItemOrders withDestinations(Map<String, Destination> changes)
	{
		if (!isSupported()) throw new IllegalStateException("Newer blueprint format");
		Map<String, Destination> routes = new LinkedHashMap<>(destinations);
		changes.forEach((key, target) -> { validateKey(key); routes.put(key, target); });
		return new BlueprintItemOrders(orders, null, routes);
	}

	/** Reset also releases incoming per-item destinations for this tab. */
	public BlueprintItemOrders resetTab(int tab)
	{
		BlueprintItemOrders cleared = withTab(tab, List.of());
		Map<String, Destination> routes = new LinkedHashMap<>(destinations);
		routes.values().removeIf(destination -> destination.tab == tab);
		return new BlueprintItemOrders(cleared.orders, null, routes);
	}

	public static String occurrenceKey(BankPreviewItem item, int fallbackOccurrence)
	{
		return item.getItemId() + "#" + (item.getBlueprintOccurrence() >= 0
			? item.getBlueprintOccurrence() : fallbackOccurrence);
	}

	private static void validateKey(String key)
	{
		String[] parts = key.split("#", -1);
		if (parts.length == 2)
		{
			int id = Integer.parseInt(parts[0]), occurrence = Integer.parseInt(parts[1]);
			if (id > 0 && id != ItemID.BANK_FILLER && occurrence >= 0 && occurrence < BANK_CAPACITY
				&& key.equals(id + "#" + occurrence)) return;
		}
		throw new IllegalArgumentException("Invalid physical item identity");
	}

	public static final class Destination
	{
		public final int tab;
		public final String originalTag;
		public final String tag;
		private final boolean captured;
		public Destination(int tab, String originalTag, String tag)
		{
			this(tab, originalTag, tag, false);
		}
		boolean isCaptured() { return captured; }
		private Destination(int tab, String originalTag, String tag, boolean captured)
		{
			if (tab < 0 || tab >= BankLayoutPlan.DESTINATION_COUNT) throw new IllegalArgumentException("Invalid tab");
			BankTags.byKey(originalTag);
			BankTags.byKey(tag);
			this.tab = tab;
			this.originalTag = originalTag;
			this.tag = tag;
			this.captured = captured;
		}
	}

	public BankOrganizationPreview apply(BankOrganizationPreview preview)
	{
		return apply(preview, BankLayoutPlan.defaultFor(preview.getPreset()));
	}

	public BankOrganizationPreview apply(BankOrganizationPreview preview, BankLayoutPlan plan)
	{
		return apply(preview, plan, (id, target) -> false);
	}

	BankOrganizationPreview apply(BankOrganizationPreview preview, BankLayoutPlan plan,
		java.util.function.BiPredicate<Integer, Destination> retainSavedDestination)
	{
		if (orders.isEmpty() && destinations.isEmpty()) return preview;
		BlueprintItemOrders active = forLiveTools(preview);
		if (!active.destinations.isEmpty()) preview = active.route(preview, plan, retainSavedDestination);
		List<BankCategoryPreview> tabs = new ArrayList<>();
		for (int tab = 0; tab < preview.getCategories().size(); tab++)
		{
			BankCategoryPreview original = preview.getCategories().get(tab);
			if (!active.orders.containsKey(tab)) { tabs.add(original); continue; }
			Map<Integer, Deque<BankPreviewItem>> available = new LinkedHashMap<>();
			for (BankPreviewItem item : original.getItems())
				available.computeIfAbsent(item.getItemId(), key -> new ArrayDeque<>()).add(item);
			List<BankPreviewItem> result = new ArrayList<>();
			for (int id : active.orders.get(tab))
			{
				Deque<BankPreviewItem> copies = available.get(id);
				if (copies != null && !copies.isEmpty())
				{
					BankPreviewItem chosen = copies.removeFirst();
					result.add(chosen.withPlacementReason("Saved item position. " + chosen.getPlacementReason()));
				}
			}
			// New occurrences append in their original curated order, not by ID.
			for (BankPreviewItem item : original.getItems())
			{
				Deque<BankPreviewItem> copies = available.get(item.getItemId());
				if (!copies.isEmpty() && copies.peekFirst() == item) result.add(copies.removeFirst());
			}
			tabs.add(new BankCategoryPreview(original.getCategory(), result, true));
		}
		Map<String, List<BankBlockDescriptor>> descriptors = new LinkedHashMap<>(preview.getBlockDescriptors());
		for (int tab = 0; tab < tabs.size(); tab++)
			if (tabs.get(tab).hasManualOrder())
				for (String tag : plan.getTagKeys(tab)) descriptors.remove(tag);
		return new BankOrganizationPreview(preview.getPreset(), tabs, preview.getTagCounts(), descriptors);
	}

	private BankOrganizationPreview route(BankOrganizationPreview preview, BankLayoutPlan plan,
		java.util.function.BiPredicate<Integer, Destination> retainSavedDestination)
	{
		boolean captured = isCaptured();
		List<List<BankPreviewItem>> routed = new ArrayList<>();
		for (int i = 0; i < preview.getCategories().size(); i++) routed.add(new ArrayList<>());
		Map<Integer, Integer> occurrences = new LinkedHashMap<>();
		Set<Integer> modified = new HashSet<>();
		for (int tab = 0; tab < preview.getCategories().size(); tab++)
		{
			for (BankPreviewItem item : preview.getCategories().get(tab).getItems())
			{
				if (captured && item.isBlank()) continue;
				int occurrence = occurrences.merge(item.getItemId(), 1, Integer::sum) - 1;
				BankPreviewItem identified = item.withBlueprintOccurrence(occurrence);
				Destination target = destinations.get(occurrenceKey(identified, occurrence));
				boolean savedTagApplies = target != null && (BankTags.sameOriginalTag(target.originalTag,item.getLayoutTagKey())
					|| retainSavedDestination.test(item.getItemId(), target));
				if (target != null && target.tab < routed.size()
					&& (target.captured || savedTagApplies
						&& plan != null && plan.destinationOf(target.tag) == target.tab))
				{
					BankPreviewItem placed = savedTagApplies ? identified.withLayoutTag(target.tag) : identified;
					routed.get(target.tab).add(placed.withPlacementReason(target.captured
						? "Saved bank position. " + (savedTagApplies ? "Saved category." : item.getPlacementReason())
						: "Saved item destination."));
					modified.add(tab);
					modified.add(target.tab);
				}
				else routed.get(tab).add(identified);
			}
		}
		Map<String, Set<Integer>> counted = new LinkedHashMap<>();
		List<BankCategoryPreview> tabs = new ArrayList<>();
		for (int tab = 0; tab < routed.size(); tab++)
		{
			for (BankPreviewItem item : routed.get(tab))
				if (!item.isPlaceholder() && item.getLayoutTagKey() != null)
					counted.computeIfAbsent(item.getLayoutTagKey(), key -> new HashSet<>()).add(item.getItemId());
			tabs.add(new BankCategoryPreview(preview.getCategories().get(tab).getCategory(), routed.get(tab), modified.contains(tab)));
		}
		Map<String, Integer> counts = new LinkedHashMap<>();
		counted.forEach((tag, ids) -> counts.put(tag, ids.size()));
		return new BankOrganizationPreview(preview.getPreset(), tabs, counts, preview.getBlockDescriptors());
	}

	public String serialize()
	{
		if (futureValue != null) return futureValue;
		if (orders.isEmpty() && destinations.isEmpty()) return "";
		StringBuilder out = new StringBuilder(isCaptured() ? "v2" : "v1");
		orders.forEach((tab, ids) -> {
			out.append('|').append(tab).append(':');
			for (int i = 0; i < ids.size(); i++)
			{
				if (i > 0) out.append(',');
				out.append(ids.get(i));
			}
		});
		destinations.forEach((key, target) -> out.append(target.captured ? "|c:" : "|r:").append(key).append(':')
			.append(target.tab).append(':').append(target.originalTag).append(':').append(target.tag));
		return out.toString();
	}
}

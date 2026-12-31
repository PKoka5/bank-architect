package com.pkoka5.ironmanbankarchitect.guide;

import com.pkoka5.ironmanbankarchitect.guide.BankTabPlan.TargetTab;
import com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem;
import java.util.*;

/**
 * Pure tab-aware route planner. It first builds clean category buckets from
 * Main and then sorts each section using the selected Swap or Insert mode.
 */
public final class TabRouteAdvisor
{
	public static final int MAX_TABS = 9;

	private TabRouteAdvisor()
	{
	}

	public static Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts)
	{
		return assess(actualItemIds, plan, tabCounts, 0);
	}

	/**
	 * @param focusTabNumber 1-based bank tab whose interior sorting should be
	 * served first (the tab the player is currently viewing); 0 for the
	 * default order. Earlier phases (recovery, collapse, create, distribute)
	 * are unaffected because those require the All items view anyway.
	 */
	public static Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
		int focusTabNumber)
	{
		return assess(actualItemIds, plan, tabCounts, focusTabNumber, RearrangeMode.SWAP);
	}

	/**
	 * @param mode bank rearrange mode the player has selected. Only the sorting
	 * phase differs: swap mode advises same-section exchanges, insert mode
	 * advises same-section drops. Collapse, create, distribute, transfer, and
	 * return-to-main drags behave identically in both modes.
	 */
	public static Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
		int focusTabNumber, RearrangeMode mode)
	{
		Objects.requireNonNull(actualItemIds, "actualItemIds");
		Objects.requireNonNull(plan, "plan");
		Objects.requireNonNull(tabCounts, "tabCounts");
		Objects.requireNonNull(mode, "mode");

		if (tabCounts.length != MAX_TABS || plan.getNumberedTabs().size() > MAX_TABS)
		{
			return Assessment.invalid(Status.UNSTABLE_BANK);
		}

		Assessment problem = validateItems(actualItemIds, plan.getFlattenedItems());
		if (problem != null) return problem;

		int currentTabs = leadingTabCount(tabCounts);
		if (currentTabs < 0) return Assessment.invalid(Status.UNSTABLE_BANK);
		int mainStart = sumLeadingCounts(tabCounts, currentTabs);
		if (mainStart > actualItemIds.length) return Assessment.invalid(Status.UNSTABLE_BANK);

		List<TargetTab> targets = plan.getNumberedTabs();
		boolean cleanBuckets = isCleanBucketSkeleton(actualItemIds, plan, tabCounts, currentTabs);
		Move tabReorder = cleanBuckets ? null : firstTabReorder(actualItemIds, targets, tabCounts, currentTabs);
		if (tabReorder != null)
			return Assessment.ready(tabReorder, Progress.outsideSorting(Phase.REORDERING, 0, 1));
		Map<Integer, BankPreviewItem> itemById = new HashMap<>();
		for (BankPreviewItem item : plan.getFlattenedItems()) itemById.put(item.getItemId(), item);
		Map<Integer, TargetTab> destinations = new HashMap<>();
		for (TargetTab target : targets)
			for (BankPreviewItem item : target.getItems()) destinations.put(item.getItemId(), target);

		if (!cleanBuckets)
		{
			Assessment recovery = recoveryAssessment(actualItemIds, plan, tabCounts, currentTabs,
				itemById, destinations);
			if (recovery != null) return recovery;
			if (currentTabs == 0)
			{
				return Assessment.invalid(Status.UNSTABLE_BANK);
			}
			TargetTab target = currentTabs <= targets.size() ? targets.get(currentTabs - 1) : null;
			return Assessment.ready(Move.collapseTab(currentTabs, target),
				Progress.outsideSorting(Phase.REPAIRING, 0, currentTabs));
		}

		if (currentTabs < targets.size())
		{
			TargetTab target = targets.get(currentTabs);
			int preferred = target.getItems().get(0).getItemId();
			int slot = firstMainSource(actualItemIds, mainStart, id -> id == preferred);
			if (slot < 0) slot = firstMainSource(actualItemIds, mainStart, id -> destinations.get(id) == target);
			Progress creating = Progress.outsideSorting(Phase.CREATING, currentTabs, targets.size());
			if (slot < 0) return Assessment.blocked(Status.UNSTABLE_BANK, creating, List.of());
			return Assessment.ready(Move.toTab(MoveType.DRAG_TO_NEW_TAB, itemById.get(actualItemIds[slot]),
				slot, 0, target), creating);
		}

		Progress distribution = Progress.outsideSorting(Phase.DISTRIBUTING, mainStart,
			plan.getFlattenedItems().size() - plan.getMainItems().size());
		Move append = nextAppendFriendlyDistribution(actualItemIds, mainStart, targets, tabCounts, itemById, mode);
		if (append != null) return Assessment.ready(append, distribution);
		for (int slot = mainStart; slot < actualItemIds.length; slot++)
		{
			int id = actualItemIds[slot];
			TargetTab target = destinations.get(id);
			if (target != null)
				return Assessment.ready(Move.toTab(MoveType.DISTRIBUTE_TO_TAB, itemById.get(id), slot, 0, target), distribution);
		}

		if (!hasExactSectionMembership(actualItemIds, plan, tabCounts, mainStart))
			return Assessment.blocked(Status.UNSTABLE_BANK, distribution, List.of());

		List<BankPreviewItem> effective = plan.effectiveItems(actualItemIds, tabCounts);
		int correctPositions = correctPositionCount(actualItemIds, effective);
		Progress sorting = Progress.sorting(correctPositions, actualItemIds.length, mode,
			estimatedRemainingSwaps(actualItemIds, effective),
			minimumRemainingInserts(actualItemIds, plan, mainStart, effective));
		// Serve the viewed tab first, then Main, then the remaining numbered tabs.
		Set<Integer> order = new LinkedHashSet<>();
		if (focusTabNumber >= 1 && focusTabNumber <= targets.size()) order.add(focusTabNumber);
		for (int tab = 0; tab <= targets.size(); tab++) order.add(tab);
		for (int tab : order)
		{
			TargetTab target = tab == 0 ? null : targets.get(tab - 1);
			int start = tab == 0 ? mainStart : sumLeadingCounts(tabCounts, tab - 1);
			int end = tab == 0 ? effective.size() : start + tabCounts[tab - 1];
			Move move = nextSectionMove(mode, actualItemIds, start, effective.subList(start, end),
				tab, target == null ? 1 : target.getBlueprintCategoryNumber(),
				target == null ? plan.getMainCategoryName() : target.getCategoryName());
			if (move != null) return Assessment.ready(move, sorting);
		}

		return Assessment.blocked(Status.COMPLETE,
			Progress.complete(actualItemIds.length), List.of());
	}

	/** Adjacent header drags have identical results whether the game swaps or inserts tabs. */
	private static Move firstTabReorder(int[] ids, List<TargetTab> targets, int[] counts, int tabs)
	{
		if (tabs < 2) return null;
		List<Map<Integer, Integer>> observed = new ArrayList<>();
		List<Map<Integer, Integer>> planned = new ArrayList<>();
		for (TargetTab target : targets) planned.add(itemCounts(target.getItems()));
		int[] destinations = new int[tabs];
		Set<Integer> matched = new HashSet<>();
		boolean permutation = tabs <= targets.size();
		int start = 0;
		for (int tab = 0; tab < tabs; tab++)
		{
			Map<Integer, Integer> members = sectionCounts(ids, start, start + counts[tab]);
			observed.add(members);
			start += counts[tab];
			int destination = -1;
			for (int target = 0; target < planned.size(); target++)
				if (foreignMembers(members, planned.get(target)) == 0)
				{
					if (destination >= 0) { destination = -1; break; }
					destination = target;
				}
			destinations[tab] = destination;
			permutation &= destination >= 0 && destination < tabs && matched.add(destination);
		}
		while (planned.size() < tabs) planned.add(Collections.emptyMap());
		for (int tab = 0; tab + 1 < tabs; tab++)
		{
			boolean improves = permutation ? destinations[tab] > destinations[tab + 1]
				: (destinations[tab] == tab + 1 || destinations[tab + 1] == tab)
					&& foreignMembers(observed.get(tab), planned.get(tab + 1))
					+ foreignMembers(observed.get(tab + 1), planned.get(tab))
					<= foreignMembers(observed.get(tab), planned.get(tab))
						+ foreignMembers(observed.get(tab + 1), planned.get(tab + 1)) - 2;
			if (improves) return Move.reorderTabs(tab + 1, tab + 2);
		}
		return null;
	}

	private static int foreignMembers(Map<Integer, Integer> observed, Map<Integer, Integer> planned)
	{
		int foreign = 0;
		for (Map.Entry<Integer, Integer> entry : observed.entrySet())
			foreign += Math.max(0, entry.getValue() - planned.getOrDefault(entry.getKey(), 0));
		return foreign;
	}

	static boolean isCleanBucketSkeleton(int[] actualItemIds, BankTabPlan plan,
		int[] tabCounts, int currentTabs)
	{
		List<TargetTab> targets = plan.getNumberedTabs();
		if (currentTabs > targets.size())
		{
			return false;
		}

		int sectionStart = 0;
		for (int tabIndex = 0; tabIndex < currentTabs; tabIndex++)
		{
			int count = tabCounts[tabIndex];
			TargetTab target = targets.get(tabIndex);
			if (count <= 0 || count > target.getItems().size()
				|| sectionStart + count > actualItemIds.length)
			{
				return false;
			}
			Map<Integer, Integer> targetCounts = itemCounts(target.getItems());
			for (int slot = sectionStart; slot < sectionStart + count; slot++)
			{
				if (!decrementItemCount(targetCounts, actualItemIds[slot]))
				{
					return false;
				}
			}
			sectionStart += count;
		}
		return true;
	}

	/** Count all misplaced copies while finding the first one that can be moved safely. */
	private static Assessment recoveryAssessment(int[] ids, BankTabPlan plan, int[] counts,
		int currentTabs, Map<Integer, BankPreviewItem> items, Map<Integer, TargetTab> destinations)
	{
		List<TargetTab> targets = plan.getNumberedTabs();
		// Recovery cannot create a missing tab or seed one from Main. Collapse first
		// when no sequence of transfers between the current tabs can repair them.
		if (currentTabs > targets.size()) return null;
		Set<Integer> numbered = new HashSet<>();
		Move first = null;
		int foreign = 0;
		int slot = 0;
		for (int tab = 0; tab < currentTabs; tab++)
		{
			Map<Integer, Integer> remaining = tab < targets.size()
				? itemCounts(targets.get(tab).getItems()) : Map.of();
			int end = slot + counts[tab];
			for (; slot < end; slot++)
			{
				int id = ids[slot];
				numbered.add(id);
				if (decrementItemCount(remaining, id)) continue;
				foreign++;
				TargetTab target = destinations.get(id);
				if (target != null && target.getBankTabNumber() > currentTabs) return null;
				if (first != null || counts[tab] <= 1) continue;
				if (target == null)
					first = Move.returnToMain(items.get(id), slot, tab + 1, plan.getMainCategoryName());
				else
					first = Move.toTab(MoveType.TRANSFER_TO_TAB, items.get(id), slot, tab + 1, target);
			}
		}
		if (first == null) return null;
		for (int tab = 0; tab < currentTabs; tab++)
			if (targets.get(tab).getItems().stream().noneMatch(item -> numbered.contains(item.getItemId()))) return null;
		return Assessment.ready(first, Progress.outsideSorting(Phase.RECOVERING, 0, foreign));
	}

	private static boolean hasExactSectionMembership(int[] actualItemIds, BankTabPlan plan,
		int[] tabCounts, int mainStart)
	{
		List<TargetTab> targets = plan.getNumberedTabs();
		int sectionStart = 0;
		for (int tabIndex = 0; tabIndex < targets.size(); tabIndex++)
		{
			TargetTab target = targets.get(tabIndex);
			if (tabCounts[tabIndex] != target.getItems().size()
				|| !sectionCounts(actualItemIds, sectionStart,
					sectionStart + tabCounts[tabIndex]).equals(itemCounts(target.getItems())))
			{
				return false;
			}
			sectionStart += tabCounts[tabIndex];
		}
		return actualItemIds.length - mainStart == plan.getMainItems().size()
			&& sectionCounts(actualItemIds, mainStart, actualItemIds.length)
				.equals(itemCounts(plan.getMainItems()));
	}

	/**
	 * Anchored cycle walk: the first mismatched slot is the fixed pickup anchor.
	 * Each advised swap drags the anchor's occupant to that item's final slot, so
	 * the displaced item lands back on the anchor and the player keeps grabbing
	 * from one unchanged slot until the cycle closes and the anchor becomes
	 * correct. Every swap still fixes at least one slot, so the total stays at
	 * the exact lower bound {@code n - permutation cycles}, but consecutive
	 * pickups no longer jump between interleaved cycles.
	 */
	private static Move nextSectionSwap(int[] actualItemIds, int sectionStart,
		List<BankPreviewItem> targetItems, int targetTab, int blueprintTabNumber,
		String categoryName)
	{
		int[] targetOffsets = ItemOccurrenceMatcher.targetOffsets(actualItemIds,
			sectionStart, targetItems);
		if (targetOffsets == null)
		{
			return null;
		}

		for (int offset = 0; offset < targetItems.size(); offset++)
		{
			int anchorSlot = sectionStart + offset;
			int homeOffset = targetOffsets[offset];
			if (homeOffset == offset)
			{
				continue;
			}
			BankPreviewItem occupant = targetItems.get(homeOffset);
			return Move.swapSection(occupant, anchorSlot, sectionStart + homeOffset,
				targetTab, blueprintTabNumber, categoryName);
		}
		return null;
	}

	private static Move nextSectionMove(RearrangeMode mode, int[] actualItemIds, int sectionStart,
		List<BankPreviewItem> targetItems, int targetTab, int blueprintTabNumber,
		String categoryName)
	{
		if (mode == RearrangeMode.SWAP)
		{
			return nextSectionSwap(actualItemIds, sectionStart, targetItems, targetTab,
				blueprintTabNumber, categoryName);
		}

		SectionInsertPlanner.Step step = SectionInsertPlanner.nextStep(actualItemIds,
			sectionStart, targetItems);
		return step == null ? null
			: Move.insertSection(step.getItem(), step.getFromSlot(), step.getDropSlot(),
				step.getAnchorItemId(), targetTab, blueprintTabNumber, categoryName);
	}

	/**
	 * Exact remaining-insert lower bound for the sorting phase. Counted per
	 * section because an insert may not cross a section boundary, unlike the
	 * swap bound where a permutation cycle never leaves its own section once
	 * membership is exact.
	 */
	private static int minimumRemainingInserts(int[] actualItemIds, BankTabPlan plan,
		int mainStart, List<BankPreviewItem> effective)
	{
		int total = SectionInsertPlanner.minimumRemainingInserts(actualItemIds, mainStart,
			effective.subList(mainStart, effective.size()));
		int sectionStart = 0;
		for (TargetTab target : plan.getNumberedTabs())
		{
			total += SectionInsertPlanner.minimumRemainingInserts(actualItemIds, sectionStart,
				effective.subList(sectionStart, sectionStart + target.getItems().size()));
			sectionStart += target.getItems().size();
		}
		return total;
	}

	private static Move nextAppendFriendlyDistribution(int[] actualItemIds, int mainStart,
		List<TargetTab> targets, int[] tabCounts, Map<Integer, BankPreviewItem> itemById,
		RearrangeMode mode)
	{
		int sectionStart = 0;
		for (TargetTab target : targets)
		{
			int count = tabCounts[target.getBankTabNumber() - 1];
			if (count >= target.getItems().size())
			{
				sectionStart += count;
				continue;
			}
			int appendItemId = mode == RearrangeMode.INSERT || hasRepeatedItemIds(target.getItems())
				? firstMissingTargetItemId(actualItemIds, sectionStart, count, target.getItems())
				: cycleClosingAppendItemId(actualItemIds, sectionStart, count, target.getItems());
			int sourceSlot = firstMainSource(actualItemIds, mainStart, id -> id == appendItemId);
			if (sourceSlot >= 0)
				return Move.toTab(MoveType.DISTRIBUTE_TO_TAB, itemById.get(appendItemId), sourceSlot, 0, target);
			sectionStart += count;
		}
		return null;
	}

	private static boolean hasRepeatedItemIds(List<BankPreviewItem> items)
	{
		return itemCounts(items).size() < items.size();
	}

	private static int firstMissingTargetItemId(int[] actualItemIds, int sectionStart,
		int currentCount, List<BankPreviewItem> targetItems)
	{
		Map<Integer, Integer> remainingCounts = itemCounts(targetItems);
		for (int slot = sectionStart; slot < sectionStart + currentCount; slot++)
		{
			remainingCounts.computeIfPresent(actualItemIds[slot],
				(ignored, count) -> count > 1 ? count - 1 : null);
		}
		for (BankPreviewItem targetItem : targetItems)
		{
			if (remainingCounts.getOrDefault(targetItem.getItemId(), 0) > 0)
			{
				return targetItem.getItemId();
			}
		}
		throw new IllegalArgumentException("partial section contains too many planned items");
	}

	/**
	 * Selects the remaining item that maximizes the permutation-cycle count after append.
	 *
	 * <p>If the item expected at the append slot is still in Main, appending it creates a fixed
	 * point. If it is already misplaced in the fixed tab prefix, that prefix contains one open
	 * path ending at the append slot. Following predecessor items back to the path start identifies
	 * the still-unplaced item that closes the whole path into one cycle. Closing every path
	 * independently maximizes cycles and therefore minimizes the later swap count {@code n-cycles}.
	 * No search tree is required.</p>
	 */
	static int cycleClosingAppendItemId(int[] actualItemIds, int sectionStart, int currentCount,
		List<BankPreviewItem> targetItems)
	{
		if (sectionStart < 0 || currentCount < 0
			|| sectionStart + currentCount > actualItemIds.length
			|| currentCount >= targetItems.size())
		{
			throw new IllegalArgumentException("invalid partial section bounds");
		}

		Map<Integer, Integer> prefixPositionByItemId = new HashMap<>();
		for (int position = 0; position < currentCount; position++)
		{
			prefixPositionByItemId.put(actualItemIds[sectionStart + position], position);
		}

		int pathStart = currentCount;
		boolean[] visitedPrefixPositions = new boolean[currentCount];
		while (true)
		{
			int itemId = targetItems.get(pathStart).getItemId();
			Integer predecessor = prefixPositionByItemId.get(itemId);
			if (predecessor == null)
			{
				return itemId;
			}
			if (visitedPrefixPositions[predecessor])
			{
				throw new IllegalArgumentException("partial section does not form an open append path");
			}
			visitedPrefixPositions[predecessor] = true;
			pathStart = predecessor;
		}
	}

	/** Returns a blocking assessment, or null when the contents match. */
	private static Assessment validateItems(int[] actualItemIds, List<BankPreviewItem> plannedItems)
	{
		Map<Integer, Integer> plannedCounts = new HashMap<>();
		for (BankPreviewItem item : plannedItems)
		{
			if (item == null || item.isBlank() || item.getItemId() <= 0)
			{
				return Assessment.invalid(Status.UNSUPPORTED_PLAN);
			}
			plannedCounts.merge(item.getItemId(), 1, Integer::sum);
		}

		Map<Integer, Integer> actualCounts = new HashMap<>();
		for (int itemId : actualItemIds)
		{
			if (itemId <= 0)
			{
				return Assessment.invalid(Status.UNSTABLE_BANK);
			}
			actualCounts.merge(itemId, 1, Integer::sum);
		}
		if (actualCounts.equals(plannedCounts)) return null;
		List<Integer> duplicates = ItemOccurrenceMatcher.excessRepeatedItemIds(actualCounts, plannedCounts);
		return duplicates.isEmpty() ? Assessment.invalid(Status.RESCAN_REQUIRED)
			: Assessment.blocked(Status.DUPLICATE_ITEMS, Progress.none(), duplicates);
	}

	private static int firstMainSource(int[] ids, int start, java.util.function.IntPredicate matches)
	{
		for (int slot = start; slot < ids.length; slot++)
			if (matches.test(ids[slot])) return slot;
		return -1;
	}

	/**
	 * Deterministic unrestricted swap estimate. It is exact when item IDs are
	 * unique. With duplicate IDs, another occurrence pairing can require fewer
	 * swaps than this stable pairing.
	 */
	static int estimatedRemainingSwaps(int[] actualItemIds, List<BankPreviewItem> targetItems)
	{
		int[] targetOffsets = ItemOccurrenceMatcher.targetOffsets(actualItemIds, 0, targetItems);
		if (targetOffsets == null)
		{
			throw new IllegalArgumentException("actual and target item occurrences must match");
		}
		boolean[] visited = new boolean[actualItemIds.length];
		int cycles = 0;
		for (int start = 0; start < actualItemIds.length; start++)
		{
			if (visited[start])
			{
				continue;
			}
			cycles++;
			int slot = start;
			while (!visited[slot])
			{
				visited[slot] = true;
				slot = targetOffsets[slot];
			}
		}
		return actualItemIds.length - cycles;
	}

	private static int correctPositionCount(int[] actualItemIds, List<BankPreviewItem> targetItems)
	{
		int correct = 0;
		for (int slot = 0; slot < actualItemIds.length; slot++)
		{
			if (actualItemIds[slot] == targetItems.get(slot).getItemId())
			{
				correct++;
			}
		}
		return correct;
	}

	private static Map<Integer, Integer> itemCounts(List<BankPreviewItem> items)
	{
		Map<Integer, Integer> result = new HashMap<>();
		for (BankPreviewItem item : items)
		{
			result.merge(item.getItemId(), 1, Integer::sum);
		}
		return result;
	}

	private static Map<Integer, Integer> sectionCounts(int[] itemIds, int start, int end)
	{
		Map<Integer, Integer> result = new HashMap<>();
		for (int slot = start; slot < end; slot++)
		{
			result.merge(itemIds[slot], 1, Integer::sum);
		}
		return result;
	}

	private static int leadingTabCount(int[] tabCounts)
	{
		int tabs = 0;
		boolean ended = false;
		for (int count : tabCounts)
		{
			if (count < 0)
			{
				return -1;
			}
			if (count == 0)
			{
				ended = true;
			}
			else if (ended)
			{
				return -1;
			}
			else
			{
				tabs++;
			}
		}
		return tabs;
	}

	private static int sumLeadingCounts(int[] tabCounts, int currentTabs)
	{
		int sum = 0;
		for (int tabIndex = 0; tabIndex < currentTabs; tabIndex++)
		{
			sum += tabCounts[tabIndex];
		}
		return sum;
	}

	/**
	 * Pins one recommendation while only widgets/scrolling change and verifies
	 * the bank transition before advancing.
	 */
	public static final class Session
	{
		private BankTabPlan pinnedPlan;
		private int[] pinnedActualItemIds;
		private int[] pinnedTabCounts;
		private int pinnedFocusTab;
		private Assessment pinnedAssessment;
		private int[] pendingActualItemIds;
		private int[] pendingTabCounts;
		private int pendingSinceTick;
		private int syntheticTick;
		private int focusTabNumber;
		private RearrangeMode mode = RearrangeMode.SWAP;

		public Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts)
		{
			return assess(actualItemIds, plan, tabCounts, ++syntheticTick);
		}

		public Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
			int tickCount)
		{
			return assess(actualItemIds, plan, tabCounts, tickCount, 0);
		}

		public Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
			int tickCount, int focusTabNumber)
		{
			return assess(actualItemIds, plan, tabCounts, tickCount, focusTabNumber,
				RearrangeMode.SWAP);
		}

		public Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
			int tickCount, int focusTabNumber, RearrangeMode mode)
		{
			return assess(actualItemIds, plan, tabCounts, tickCount, focusTabNumber, mode, true);
		}

		public Assessment assess(int[] actualItemIds, BankTabPlan plan, int[] tabCounts,
			int tickCount, int focusTabNumber, RearrangeMode mode, boolean verifyMove)
		{
			Objects.requireNonNull(actualItemIds, "actualItemIds");
			Objects.requireNonNull(plan, "plan");
			Objects.requireNonNull(tabCounts, "tabCounts");
			Objects.requireNonNull(mode, "mode");

			this.focusTabNumber = focusTabNumber;
			if (pinnedPlan != plan || this.mode != mode)
			{
				// Switching rearrange mode invalidates the pinned advice: the
				// pending drag would be verified against the wrong transform.
				reset();
				pinnedPlan = plan;
				this.mode = mode;
			}
			if (pinnedAssessment != null
				&& Arrays.equals(pinnedActualItemIds, actualItemIds)
				&& Arrays.equals(pinnedTabCounts, tabCounts))
			{
				if (pinnedFocusTab != focusTabNumber)
				{
					// Only the viewed tab changed; the bank itself did not, so
					// recompute directly without transition verification.
					pin(actualItemIds, tabCounts, TabRouteAdvisor.assess(actualItemIds, plan,
						tabCounts, focusTabNumber, mode));
				}
				clearPending();
				return pinnedAssessment;
			}

			if (verifyMove && pinnedAssessment != null)
			{
				if (pinnedAssessment.getStatus() != Status.READY
					|| !transitionMatches(pinnedActualItemIds, pinnedTabCounts,
						actualItemIds, tabCounts, pinnedAssessment.getMove().get()))
				{
					return recoverAlternative(actualItemIds, plan, tabCounts, tickCount);
				}
			}

			pin(actualItemIds, tabCounts, TabRouteAdvisor.assess(actualItemIds, plan, tabCounts,
				focusTabNumber, mode));
			return pinnedAssessment;
		}

		private Assessment recoverAlternative(int[] actualItemIds, BankTabPlan plan,
			int[] tabCounts, int tickCount)
		{
			if (!Arrays.equals(pendingActualItemIds, actualItemIds)
				|| !Arrays.equals(pendingTabCounts, tabCounts))
			{
				pendingActualItemIds = actualItemIds.clone();
				pendingTabCounts = tabCounts.clone();
				pendingSinceTick = tickCount;
			}
			if (tickCount <= pendingSinceTick)
			{
				return Assessment.blocked(Status.WAITING_FOR_BANK,
					pinnedAssessment.getProgress(), List.of());
			}
			Assessment alternative = TabRouteAdvisor.assess(actualItemIds, plan, tabCounts,
				focusTabNumber, mode);
			if (isContentsMismatch(alternative))
			{
				// The bank gained or lost an item: a deposit, a withdrawal or a
				// released placeholder. No drag happened that the player could
				// undo, so say the plan is stale. The pinned move stays, so
				// putting the item back resumes it.
				return alternative;
			}
			if (isSafeAlternative(alternative)
				&& (matchesSafeManualTransition(pinnedActualItemIds, pinnedTabCounts,
					actualItemIds, tabCounts, mode)
					|| Arrays.equals(pinnedTabCounts, tabCounts)
						&& changesOnlyKeptOrder(pinnedActualItemIds, actualItemIds, plan, tabCounts)))
			{
				pin(actualItemIds, tabCounts, alternative);
				return pinnedAssessment;
			}
			return Assessment.blocked(Status.MANUAL_RECOVERY_REQUIRED,
				pinnedAssessment.getProgress(), List.of());
		}

		private static boolean isContentsMismatch(Assessment assessment)
		{
			return assessment.getStatus() == Status.RESCAN_REQUIRED
				|| assessment.getStatus() == Status.DUPLICATE_ITEMS;
		}

		private static boolean isSafeAlternative(Assessment assessment)
		{
			return assessment.getStatus() == Status.COMPLETE
				|| assessment.getStatus() == Status.READY
					&& assessment.getProgress().getPhase() != Phase.REPAIRING;
		}

		private void pin(int[] actualItemIds, int[] tabCounts, Assessment assessment)
		{
			pinnedActualItemIds = actualItemIds.clone();
			pinnedTabCounts = tabCounts.clone();
			pinnedFocusTab = focusTabNumber;
			// A fresh assessment knows only the remaining misplaced items.
			// Carry the session total across accepted snapshots in this recovery phase.
			Progress current = assessment.getProgress();
			if (current.getPhase() == Phase.RECOVERING && pinnedAssessment != null
				&& pinnedAssessment.getProgress().getPhase() == Phase.RECOVERING)
			{
				int total = Math.max(pinnedAssessment.getProgress().getTotal(), current.getTotal());
				assessment = Assessment.ready(assessment.getMove().get(),
					Progress.outsideSorting(Phase.RECOVERING, total - current.getTotal(), total));
			}
			pinnedAssessment = assessment;
			clearPending();
		}

		private void clearPending()
		{
			pendingActualItemIds = null;
			pendingTabCounts = null;
			pendingSinceTick = 0;
		}

		public void reset()
		{
			pinnedPlan = null;
			pinnedActualItemIds = null;
			pinnedTabCounts = null;
			pinnedAssessment = null;
			clearPending();
		}
	}

	private static boolean changesOnlyKeptOrder(int[] before, int[] after, BankTabPlan plan, int[] counts)
	{
		if (before.length != after.length) return false;
		List<TargetTab> tabs = plan.getNumberedTabs();
		if (leadingTabCount(counts) != tabs.size()) return false;
		int start = 0;
		for (int index = 0; index <= tabs.size(); index++)
		{
			int end = index < tabs.size() ? start + counts[index] : before.length;
			int destination = index < tabs.size() ? tabs.get(index).getBlueprintCategoryNumber() - 1 : 0;
			if (plan.keepsCurrentOrder(destination))
			{
				if (!sectionCounts(before, start, end).equals(sectionCounts(after, start, end))) return false;
			}
			else for (int slot = start; slot < end; slot++) if (before[slot] != after[slot]) return false;
			start = end;
		}
		return true;
	}

	private static boolean matchesSafeManualTransition(int[] beforeItems, int[] beforeCounts,
		int[] afterItems, int[] afterCounts, RearrangeMode mode)
	{
		if (!sameItemCounts(beforeItems, afterItems)
			|| beforeCounts.length != afterCounts.length
			|| !hasValidSectionBounds(beforeItems, beforeCounts)
			|| !hasValidSectionBounds(afterItems, afterCounts))
		{
			return false;
		}
		int beforeTabs = leadingTabCount(beforeCounts);
		int afterTabs = leadingTabCount(afterCounts);
		if (beforeTabs < 0 || afterTabs < beforeTabs || afterTabs > beforeTabs + 1)
		{
			return false;
		}
		if (afterTabs == beforeTabs + 1)
		{
			return beforeTabs < afterCounts.length && afterCounts[beforeTabs] == 1
				&& matchesTabMove(beforeItems, beforeCounts, afterItems, afterCounts,
					afterItems[sumLeadingCounts(afterCounts, beforeTabs)], -1, beforeTabs, true);
		}
		for (int tab = 1; tab < beforeTabs; tab++)
			if (matchesTabReorder(beforeItems, beforeCounts, afterItems, afterCounts, tab, tab + 1)) return true;

		int increased = -1;
		int decreased = -1;
		for (int index = 0; index < beforeCounts.length; index++)
		{
			int delta = afterCounts[index] - beforeCounts[index];
			if (delta == 1 && increased < 0)
			{
				increased = index;
			}
			else if (delta == -1 && decreased < 0)
			{
				decreased = index;
			}
			else if (delta != 0)
			{
				return false;
			}
		}

		if (increased >= 0 || decreased >= 0)
		{
			int changed = increased >= 0 ? increased : decreased;
			Map<Integer, Integer> before = tabSectionCounts(beforeItems, beforeCounts, changed);
			Map<Integer, Integer> after = tabSectionCounts(afterItems, afterCounts, changed);
			Integer itemId = increased >= 0 ? singleCountDifference(before, after) : singleCountDifference(after, before);
			return itemId != null && matchesTabMove(beforeItems, beforeCounts, afterItems, afterCounts,
				itemId, decreased, increased, false);
		}
		return matchesGridChange(beforeItems, afterItems, beforeCounts, mode);
	}

	private static boolean hasValidSectionBounds(int[] items, int[] counts)
	{
		int tabs = leadingTabCount(counts);
		return tabs >= 0 && sumLeadingCounts(counts, tabs) <= items.length;
	}

	/** The first and last differences bound either a swap or one rotated interval. */
	private static boolean matchesGridChange(int[] before, int[] after, int[] counts, RearrangeMode mode)
	{
		int first = Arrays.mismatch(before, after);
		if (first < 0) return false;
		int last = before.length - 1;
		while (before[last] == after[last]) last--;
		if (first == last) return false;
		if (mode == RearrangeMode.SWAP)
			return before[first] == after[last] && before[last] == after[first]
				&& Arrays.equals(before, first + 1, last, after, first + 1, last);

		// Inserting across sections would also have changed the tab counts.
		return sameSection(counts, before.length, first, last)
			&& (Arrays.equals(after, SectionInsertPlanner.applyInsert(before, first, last))
				|| Arrays.equals(after, SectionInsertPlanner.applyInsert(before, last, first)));
	}
	/** True when both slots fall inside the same tab section or both inside main. */
	private static boolean sameSection(int[] counts, int itemCount, int firstSlot, int lastSlot)
	{
		int tabs = leadingTabCount(counts);
		if (tabs < 0 || firstSlot < 0 || lastSlot >= itemCount)
		{
			return false;
		}
		int sectionStart = 0;
		for (int tabIndex = 0; tabIndex < tabs; tabIndex++)
		{
			int sectionEnd = sectionStart + counts[tabIndex];
			if (firstSlot < sectionEnd)
			{
				return lastSlot < sectionEnd;
			}
			sectionStart = sectionEnd;
		}
		return firstSlot >= sectionStart;
	}

	private static Integer singleCountDifference(Map<Integer, Integer> smaller,
		Map<Integer, Integer> larger)
	{
		Integer changedItemId = null;
		Set<Integer> itemIds = new HashSet<>(smaller.keySet());
		itemIds.addAll(larger.keySet());
		for (int itemId : itemIds)
		{
			int difference = larger.getOrDefault(itemId, 0) - smaller.getOrDefault(itemId, 0);
			if (difference == 1 && changedItemId == null)
			{
				changedItemId = itemId;
			}
			else if (difference != 0)
			{
				return null;
			}
		}
		return changedItemId;
	}

	private static boolean transitionMatches(int[] beforeItems, int[] beforeCounts,
		int[] afterItems, int[] afterCounts, Move move)
	{
		switch (move.getType())
		{
			case REORDER_TAB:
				return matchesTabReorder(beforeItems, beforeCounts, afterItems, afterCounts,
					move.getSourceTab(), move.getTargetTab());
			case COLLAPSE_TAB:
				return matchesCollapse(beforeItems, beforeCounts,
					afterItems, afterCounts, move.getTargetTab());
			case DRAG_TO_NEW_TAB:
			case DISTRIBUTE_TO_TAB:
			case TRANSFER_TO_TAB:
			case RETURN_TO_MAIN:
				// Move stores Main as zero. The section matcher uses -1.
				return matchesTabMove(beforeItems, beforeCounts, afterItems, afterCounts,
					move.getItemId(), move.getSourceTab() - 1, move.getTargetTab() - 1,
					move.getType() == MoveType.DRAG_TO_NEW_TAB);
			case SWAP_SECTION:
			case INSERT_SECTION:
				if (!Arrays.equals(beforeCounts, afterCounts) || beforeItems.length != afterItems.length)
					return false;
				int from = move.getFromSlot(), to = move.getToSlot();
				if (from < 0 || from >= beforeItems.length || to < 0 || to >= beforeItems.length) return false;
				if (move.getType() == MoveType.INSERT_SECTION)
					return Arrays.equals(afterItems, SectionInsertPlanner.applyInsert(beforeItems, from, to));
				int[] swapped = beforeItems.clone();
				swapped[from] = beforeItems[to];
				swapped[to] = beforeItems[from];
				return Arrays.equals(swapped, afterItems);
			default:
				return false;
		}
	}

	private static boolean matchesTabReorder(int[] before, int[] counts, int[] after, int[] afterCounts,
		int source, int target)
	{
		int left = Math.min(source, target) - 1;
		if (Math.abs(source - target) != 1 || left < 0 || left + 1 >= counts.length
			|| counts.length != afterCounts.length || before.length != after.length
			|| !hasValidSectionBounds(before, counts) || !hasValidSectionBounds(after, afterCounts)
			|| counts[left] <= 0 || counts[left + 1] <= 0) return false;
		for (int tab = 0; tab < counts.length; tab++)
			if (afterCounts[tab] != counts[tab == left ? left + 1 : tab == left + 1 ? left : tab]) return false;
		int start = sumLeadingCounts(counts, left);
		int middle = start + counts[left];
		int end = middle + counts[left + 1];
		for (int slot = 0; slot < before.length; slot++)
		{
			int oldSlot = slot < start || slot >= end ? slot
				: slot < start + counts[left + 1] ? middle + slot - start : slot - counts[left + 1];
			if (after[slot] != before[oldSlot]) return false;
		}
		return true;
	}

	private static boolean matchesCollapse(int[] beforeItems, int[] beforeCounts,
		int[] afterItems, int[] afterCounts, int targetTab)
	{
		int targetIndex = targetTab - 1;
		if (!sameItemCounts(beforeItems, afterItems)
			|| targetIndex < 0 || targetIndex >= beforeCounts.length
			|| beforeCounts.length != afterCounts.length
			|| beforeCounts[targetIndex] <= 0)
		{
			return false;
		}
		for (int index = 0; index < afterCounts.length; index++)
			if (afterCounts[index] != (index < targetIndex ? beforeCounts[index] : 0)) return false;
		int end = sumLeadingCounts(beforeCounts, targetIndex);
		return end <= beforeItems.length && Arrays.equals(beforeItems, 0, end, afterItems, 0, end);
	}

	/** A new tab is a transfer from Main into the next empty numbered section. */
	private static boolean matchesTabMove(int[] before, int[] counts, int[] after, int[] afterCounts,
		int itemId, int source, int target, boolean creating)
	{
		int tabs = leadingTabCount(counts);
		if (tabs < 0 || counts.length != afterCounts.length || before.length != after.length
			|| source < -1 || source >= tabs || source == target || source >= 0 && counts[source] <= 1)
			return false;
		if (creating)
		{
			if (source != -1 || target != tabs || tabs == counts.length) return false;
		}
		else if (target < -1 || target >= tabs) return false;

		for (int i = 0; i < counts.length; i++)
			if (afterCounts[i] != counts[i] + (i == target ? 1 : 0) - (i == source ? 1 : 0)) return false;
		if (!hasValidSectionBounds(before, counts) || !hasValidSectionBounds(after, afterCounts)) return false;

		// Check every section, including Main and any newly created tab, with duplicate counts.
		int afterTabs = leadingTabCount(afterCounts);
		for (int i = -1; i < afterTabs; i++)
		{
			Map<Integer, Integer> expected = tabSectionCounts(before, counts, i);
			if (i == source && !decrementItemCount(expected, itemId)) return false;
			if (i == target) expected.merge(itemId, 1, Integer::sum);
			if (!expected.equals(tabSectionCounts(after, afterCounts, i))) return false;
		}
		return true;
	}

	private static Map<Integer, Integer> tabSectionCounts(int[] items, int[] counts, int tabIndex)
	{
		if (tabIndex < 0) return sectionCounts(items, sumLeadingCounts(counts, counts.length), items.length);
		int start = sumLeadingCounts(counts, tabIndex);
		return sectionCounts(items, start, start + counts[tabIndex]);
	}

	private static boolean decrementItemCount(Map<Integer, Integer> counts, int itemId)
	{
		Integer count = counts.get(itemId);
		if (count == null)
		{
			return false;
		}
		if (count == 1)
		{
			counts.remove(itemId);
		}
		else
		{
			counts.put(itemId, count - 1);
		}
		return true;
	}

	private static boolean sameItemCounts(int[] first, int[] second)
	{
		if (first.length != second.length)
		{
			return false;
		}
		return sectionCounts(first, 0, first.length)
			.equals(sectionCounts(second, 0, second.length));
	}

	public enum Status
	{
		READY,
		COMPLETE,
		RESCAN_REQUIRED,
		DUPLICATE_ITEMS,
		UNSTABLE_BANK,
		UNSUPPORTED_PLAN,
		WAITING_FOR_BANK,
		MANUAL_RECOVERY_REQUIRED,
		MECHANICS_MISMATCH
	}

	public enum Phase
	{
		REORDERING,
		RECOVERING,
		REPAIRING,
		CREATING,
		DISTRIBUTING,
		SORTING,
		COMPLETE
	}

	public enum MoveType
	{
		REORDER_TAB,
		COLLAPSE_TAB,
		DRAG_TO_NEW_TAB,
		DISTRIBUTE_TO_TAB,
		TRANSFER_TO_TAB,
		RETURN_TO_MAIN,
		SWAP_SECTION,
		INSERT_SECTION
	}

	public static final class Move
	{
		private final MoveType type;
		private final int itemId;
		private final String displayName;
		private final int fromSlot;
		private final int toSlot;
		private final int sourceTab;
		private final int targetTab;
		private final int blueprintTabNumber;
		private final String categoryName;
		private final int anchorItemId;

		private Move(MoveType type, int itemId, String displayName, int fromSlot,
			int toSlot, int sourceTab, int targetTab, int blueprintTabNumber,
			String categoryName)
		{
			this(type, itemId, displayName, fromSlot, toSlot, sourceTab, targetTab,
				blueprintTabNumber, categoryName, -1);
		}

		private Move(MoveType type, int itemId, String displayName, int fromSlot,
			int toSlot, int sourceTab, int targetTab, int blueprintTabNumber,
			String categoryName, int anchorItemId)
		{
			this.type = Objects.requireNonNull(type, "type");
			this.itemId = itemId;
			this.displayName = Objects.requireNonNull(displayName, "displayName");
			this.fromSlot = fromSlot;
			this.toSlot = toSlot;
			this.sourceTab = sourceTab;
			this.targetTab = targetTab;
			this.blueprintTabNumber = blueprintTabNumber;
			this.categoryName = Objects.requireNonNull(categoryName, "categoryName");
			this.anchorItemId = anchorItemId;
		}

		private static Move reorderTabs(int source, int target)
		{
			return new Move(MoveType.REORDER_TAB, -1, "Tab " + (source + 1),
				-1, -1, source, target, -1, "");
		}

		private static Move collapseTab(int tabNumber, TargetTab target)
		{
			int blueprintNumber = target == null ? tabNumber + 1
				: target.getBlueprintCategoryNumber();
			String categoryName = target == null ? "" : target.getCategoryName();
			return new Move(MoveType.COLLAPSE_TAB, -1, "Tab " + blueprintNumber,
				-1, -1, tabNumber, tabNumber, blueprintNumber, categoryName);
		}

		private static Move toTab(MoveType type, BankPreviewItem item, int sourceSlot, int sourceTab, TargetTab target)
		{
			return new Move(type, item.getItemId(), item.getDisplayName(), sourceSlot, -1,
				sourceTab, target.getBankTabNumber(), target.getBlueprintCategoryNumber(), target.getCategoryName());
		}

		private static Move returnToMain(BankPreviewItem item, int sourceSlot,
			int sourceTab, String mainCategoryName)
		{
			return new Move(MoveType.RETURN_TO_MAIN, item.getItemId(), item.getDisplayName(),
				sourceSlot, -1, sourceTab, 0, 1, mainCategoryName);
		}

		private static Move swapSection(BankPreviewItem item, int sourceSlot,
			int targetSlot, int targetTab, int blueprintTabNumber, String categoryName)
		{
			return new Move(MoveType.SWAP_SECTION, item.getItemId(), item.getDisplayName(),
				sourceSlot, targetSlot, targetTab, targetTab, blueprintTabNumber, categoryName);
		}

		private static Move insertSection(BankPreviewItem item, int sourceSlot,
			int dropSlot, int anchorItemId, int targetTab, int blueprintTabNumber,
			String categoryName)
		{
			return new Move(MoveType.INSERT_SECTION, item.getItemId(), item.getDisplayName(),
				sourceSlot, dropSlot, targetTab, targetTab, blueprintTabNumber, categoryName,
				anchorItemId);
		}

		public MoveType getType()
		{
			return type;
		}

		public int getItemId()
		{
			return itemId;
		}

		public String getDisplayName()
		{
			return displayName;
		}

		public int getFromSlot()
		{
			return fromSlot;
		}

		public int getToSlot()
		{
			return toSlot;
		}

		/**
		 * Item that currently occupies the drop slot of an insert move, or -1
		 * for every other move type. Insert guidance names this item because
		 * the drop slot index shifts as soon as the drag starts.
		 */
		public int getAnchorItemId()
		{
			return anchorItemId;
		}

		public int getTargetTab()
		{
			return targetTab;
		}

		public int getSourceTab()
		{
			return sourceTab;
		}

		public int getBlueprintTabNumber()
		{
			return blueprintTabNumber;
		}

		public String getCategoryName()
		{
			return categoryName;
		}
	}

	public static final class Assessment
	{
		private final Status status;
		private final Move move;
		private final Progress progress;
		private final List<Integer> duplicateItemIds;

		private Assessment(Status status, Move move, Progress progress,
			List<Integer> duplicateItemIds)
		{
			this.status = Objects.requireNonNull(status, "status");
			this.move = move;
			this.progress = Objects.requireNonNull(progress, "progress");
			this.duplicateItemIds = List.copyOf(
				Objects.requireNonNull(duplicateItemIds, "duplicateItemIds"));
		}

		private static Assessment ready(Move move, Progress progress)
		{
			return new Assessment(Status.READY, Objects.requireNonNull(move, "move"), progress,
				List.of());
		}

		private static Assessment invalid(Status status)
		{
			return blocked(status, Progress.none(), List.of());
		}

		private static Assessment blocked(Status status, Progress progress,
			List<Integer> duplicateItemIds)
		{
			return new Assessment(status, null, progress, duplicateItemIds);
		}

		public Status getStatus()
		{
			return status;
		}

		public Optional<Move> getMove()
		{
			return Optional.ofNullable(move);
		}

		public Progress getProgress()
		{
			return progress;
		}

		public List<Integer> getDuplicateItemIds()
		{
			return duplicateItemIds;
		}
	}

	public static final class Progress
	{
		private final Phase phase;
		private final int completed;
		private final int total;
		private final RearrangeMode mode;
		private final int estimatedRemainingSwaps;
		private final int minimumRemainingInserts;

		private Progress(Phase phase, int completed, int total, RearrangeMode mode,
			int estimatedRemainingSwaps, int minimumRemainingInserts)
		{
			this.phase = Objects.requireNonNull(phase, "phase");
			this.completed = completed;
			this.total = total;
			this.mode = Objects.requireNonNull(mode, "mode");
			this.estimatedRemainingSwaps = estimatedRemainingSwaps;
			this.minimumRemainingInserts = minimumRemainingInserts;
		}

		private static Progress none()
		{
			return outsideSorting(Phase.REPAIRING, 0, 0);
		}

		private static Progress outsideSorting(Phase phase, int completed, int total)
		{
			return new Progress(phase, completed, total, RearrangeMode.SWAP, -1, -1);
		}

		private static Progress sorting(int correct, int total, RearrangeMode mode,
			int estimatedRemainingSwaps, int minimumRemainingInserts)
		{
			return new Progress(Phase.SORTING, correct, total, mode, estimatedRemainingSwaps,
				minimumRemainingInserts);
		}

		private static Progress complete(int total)
		{
			return new Progress(Phase.COMPLETE, total, total, RearrangeMode.SWAP, 0, 0);
		}

		public Phase getPhase()
		{
			return phase;
		}

		public int getCompleted()
		{
			return completed;
		}

		public int getTotal()
		{
			return total;
		}

		/** Rearrange mode this sorting progress was assessed for. */
		public RearrangeMode getMode()
		{
			return mode;
		}

		/**
		 * Remaining drag estimate for the current mode, or -1 outside sorting.
		 * Insert mode is exact. Swap mode is exact for unique IDs and stable for
		 * duplicates, where a different occurrence pairing may be shorter.
		 */
		public int getRemainingDragsEstimate()
		{
			return mode == RearrangeMode.SWAP ? estimatedRemainingSwaps : minimumRemainingInserts;
		}

		/**
		 * Remaining drag estimate for the other mode, or -1 outside sorting.
		 */
		public int getOtherModeDragsEstimate()
		{
			return mode == RearrangeMode.SWAP ? minimumRemainingInserts : estimatedRemainingSwaps;
		}

		public int getPercent()
		{
			return total == 0 ? phase == Phase.COMPLETE ? 100 : 0 : completed * 100 / total;
		}
	}
}

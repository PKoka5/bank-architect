package com.pkoka5.ironmanbankarchitect.guide;

import com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem;
import java.util.*;
import java.util.List;



/** Matches interchangeable occurrences of one item ID to physical target slots. */
final class ItemOccurrenceMatcher
{
	private ItemOccurrenceMatcher()
	{
	}

	/**
	 * Returns the target offset assigned to every current offset. Occurrences
	 * already in a matching slot stay fixed, then the remaining equal-ID copies
	 * are paired in target order. Returns {@code null} when the section bounds or
	 * item multiplicities do not match the target.
	 */
	static int[] targetOffsets(int[] actualItemIds, int sectionStart,
		List<BankPreviewItem> targetItems)
	{
		return match(actualItemIds, sectionStart, targetItems, false);
	}

	/**
	 * Assigns equal-ID copies so that insert mode can keep a longest common
	 * subsequence in place. Remaining copies are paired in order after those
	 * optimal matches have been reserved.
	 */
	static int[] orderedTargetOffsets(int[] actualItemIds, int sectionStart,
		List<BankPreviewItem> targetItems)
	{
		return match(actualItemIds, sectionStart, targetItems, true);
	}

	private static int[] match(int[] ids, int start, List<BankPreviewItem> items, boolean ordered)
	{
		int size = items.size();
		if (start < 0 || size == 0 || start > ids.length - size) return null;
		int[] offsets = new int[size];
		Arrays.fill(offsets, -1);
		boolean[] reserved = new boolean[size];
		if (ordered && items.stream().map(BankPreviewItem::getItemId).distinct().count() < size)
			reserveSubsequence(ids, start, items, offsets, reserved);
		else
			for (int i = 0; i < size; i++)
				if (ids[start + i] == items.get(i).getItemId())
				{
					offsets[i] = i;
					reserved[i] = true;
				}

		// Every reservation pairs one current slot and one target slot.
		Map<Integer, Deque<Integer>> available = new HashMap<>();
		for (int i = 0; i < size; i++)
			if (!reserved[i]) available.computeIfAbsent(items.get(i).getItemId(), id -> new ArrayDeque<>()).add(i);
		for (int i = 0; i < size; i++)
		{
			if (offsets[i] >= 0) continue;
			Deque<Integer> copies = available.get(ids[start + i]);
			if (copies == null || copies.isEmpty()) return null;
			offsets[i] = copies.removeFirst();
		}
		return offsets;
	}

	private static void reserveSubsequence(int[] actualItemIds, int sectionStart,
		List<BankPreviewItem> targetItems, int[] targetOffsets, boolean[] assignedTarget)
	{
		int size = targetItems.size();
		int[][] commonSuffixLengths = new int[size + 1][size + 1];
		for (int current = size - 1; current >= 0; current--)
		{
			for (int target = size - 1; target >= 0; target--)
			{
				if (actualItemIds[sectionStart + current] == targetItems.get(target).getItemId())
				{
					commonSuffixLengths[current][target] =
						commonSuffixLengths[current + 1][target + 1] + 1;
				}
				else
				{
					commonSuffixLengths[current][target] = Math.max(
						commonSuffixLengths[current + 1][target],
						commonSuffixLengths[current][target + 1]);
				}
			}
		}

		int current = 0;
		int target = 0;
		while (current < size && target < size)
		{
			if (actualItemIds[sectionStart + current] == targetItems.get(target).getItemId())
			{
				targetOffsets[current] = target;
				assignedTarget[target] = true;
				current++;
				target++;
			}
			else if (commonSuffixLengths[current + 1][target]
				>= commonSuffixLengths[current][target + 1])
			{
				current++;
			}
			else
			{
				target++;
			}
		}
	}

	/** Sorted item IDs whose live occurrence count exceeds the planned count. */
	static List<Integer> excessRepeatedItemIds(Map<Integer, Integer> actualCounts,
		Map<Integer, Integer> plannedCounts)
	{
		TreeSet<Integer> result = new TreeSet<>();
		for (Map.Entry<Integer, Integer> entry : actualCounts.entrySet())
		{
			int planned = plannedCounts.getOrDefault(entry.getKey(), 0);
			if (entry.getValue() > 1 && entry.getValue() > planned)
			{
				result.add(entry.getKey());
			}
		}
		return List.copyOf(result);
	}
}

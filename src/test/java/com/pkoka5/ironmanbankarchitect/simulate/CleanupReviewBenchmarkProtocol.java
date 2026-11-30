package com.pkoka5.ironmanbankarchitect.simulate;

/** Fixed inputs for the proposed long-term cleanup-review benchmark. */
final class CleanupReviewBenchmarkProtocol
{
	static final String VERSION = "3";
	static final long[] SEEDS = {20260718L, 314159265L, 271828182L};
	static final int BANKS_PER_SEED = 200;
	static final int MIN_ITEMS = 6;
	static final int MAX_ITEMS = 120;
	/** Of the registry with line endings normalised to LF, so every checkout agrees. */
	static final String REGISTRY_SHA256 =
		"1ce30d0423fc0edcd6d8d09f2e2c4150c3510587ac0b404e191f511722b78fa6";

	private CleanupReviewBenchmarkProtocol()
	{
	}
}

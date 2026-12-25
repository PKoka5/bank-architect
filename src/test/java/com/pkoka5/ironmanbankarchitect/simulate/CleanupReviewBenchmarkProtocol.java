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
		"7e85b2e6bf351717696f901f4f0f30d8a8f13c5a7c34aa07f619b2c2c40bb4dd";

	private CleanupReviewBenchmarkProtocol()
	{
	}
}

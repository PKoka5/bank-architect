# Cleanup Review Benchmark Protocol

This note defines the proposed reproducible multi-seed benchmark for Workstream A in
`remaining-work-roadmap.md`. It is a maintainer decision pending approval. Until approved, changing
the seed list or scale requires updating this note and the test-scope
`CleanupReviewBenchmarkProtocol` together.

## Protocol version 3

| Field | Value |
|---|---|
| Protocol seeds | `20260718`, `314159265`, `271828182` |
| Banks per seed | 200 |
| Item-count range | 6-120 inclusive |
| Scenarios per sampled bank | 3 (`SHUFFLED_NO_TABS`, `RANDOM_TABS`, `NEARLY_SORTED`) |
| Sampled banks | 600 |
| Simulated scenario banks | 1,800 |
| Seed derivation within each protocol seed | `protocol seed + zero-based run index` |
| Registry resource | `src/main/resources/com/pkoka5/ironmanbankarchitect/catalog/item-registry.tsv` |
| Registry SHA-256 | `7e85b2e6bf351717696f901f4f0f30d8a8f13c5a7c34aa07f619b2c2c40bb4dd` (line endings normalised to LF) |

Version 3 adds five Imbued ancient cape and max cape states. Seeds, scale and scenarios
are unchanged. The version 2 registry's LF fingerprint was
`2f577111a105866c26b03b142895ac719ee89a455d060535252580b0b329f028`.

### Verification for issue #54

Replaying the cape changes at `6c34381` with the registry and benchmark protocol
from `adb973f` reproduced all four version 2 report fingerprints. The simulator
shuffles the entire registry before sampling. Adding five IDs changes which
items each seed selects, so the move totals below describe different banks.

| Measure | Version 2 | Version 3 |
|---|---:|---:|
| Registry IDs | 32,609 | 32,614 |
| Completed standard scenarios | 150 | 150 |
| Standard moves | 12,385 | 12,186 |
| Standard swaps | 5,446 | 5,436 |
| Standard Cleanup IDs / occurrences | 1,182 / 3,681 | 1,254 / 3,924 |
| Completed aggregate scenarios | 1,800 | 1,800 |
| Aggregate Cleanup IDs / occurrences | 9,256 / 46,770 | 9,263 / 46,881 |

None of the five new IDs appeared in either Cleanup report.

### Earlier registry changes

Version 2 adds 24 reviewed Fractured Archive reward states to the registry on
23 October 2026. Seeds, scale, scenarios and occurrence semantics are unchanged.
The old registry's LF fingerprint was
`97331c2f6826461713807b576e6b17a0dc4fd8ffdcc5e6b7ec94f79191ff96bf`.
Replaying that exact old registry with the new code and other resources preserved
all four previous report fingerprints. The expanded universe is reviewed
separately in [Fractured Archive verification](testing/fractured-archive-items-2026-10-23.md).

The three seeds are deliberately far enough apart that their 200 derived simulation-seed ranges do
not overlap. `20260718` preserves continuity with the original fixed-seed verification. The other
two values are stable, recognizable constants and do not encode an item or category preference.

The checked fingerprint makes the registry revision explicit. A changed fingerprint stops the
benchmark and requires a reviewed protocol revision; it must not be silently accepted as the same
baseline.

The fingerprint is taken over the registry with CRLF and lone CR normalised to LF. The file is
committed with normalised line endings, so a Windows checkout holds CRLF and every other checkout
holds LF for the same commit; hashing the raw bytes would make the same revision fingerprint
differently per contributor.

## Occurrence semantics

One occurrence means one sampled item in one simulated scenario bank. Each sampled bank is exercised
under all three scenarios, so an item sampled once normally contributes three occurrences. Counts
are summed across all protocol seeds.

The aggregate contains exactly sampled item IDs whose effective
`CompositeItemCatalog.DEFAULT` classification maps through the IRONMAN preset to
`storage-cleanup`. Canonical name and source constant are report labels loaded from the local
registry. They are never used to decide production classification, family membership, or routing.

CERT, PLACEHOLDER, cache-only, activity-specific, and non-bankable markers may inform manual review
of aggregate rows. They do not become broad production rules or simulator sampling filters through
this protocol.

## Invocation and outputs

Run the complete benchmark in one offline Gradle invocation:

```text
./gradlew aggregateCleanupReview
```

The task runs only test-scope Java and performs no network call or external-process merge. It writes:

- `build/reports/bank-simulation/aggregate/cleanup-review.tsv` - one row per cleanup item ID,
  ordered by occurrence count descending and then item ID ascending;
- `build/reports/bank-simulation/aggregate/metadata.tsv` - protocol inputs, registry fingerprint,
  item-universe size, aggregate totals, and every simulator outcome count.

Neither output includes a generation timestamp. With identical source, registry, Java/Gradle
environment, and protocol inputs, rerunning the task produces byte-identical files.

`-PaggregateOutput=<directory>` may redirect the generated files without changing protocol inputs.
The fixed inputs are intentionally not exposed as Gradle properties: a different seed, scale, or
item range is a different protocol revision, not the same benchmark.

## Single-run compatibility

The quick local command remains supported and unchanged:

```text
./gradlew simulateRandomBanks -PsimBanks=50 -PsimSeed=20260718
```

It continues to write `report.tsv` and sibling `cleanup-review.tsv` under
`build/reports/bank-simulation/`. The aggregate task does not read, overwrite, or merge those
single-run files.


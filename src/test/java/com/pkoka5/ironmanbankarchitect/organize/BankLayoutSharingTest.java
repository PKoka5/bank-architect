package com.pkoka5.ironmanbankarchitect.organize;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class BankLayoutSharingTest
{
	private static final BankPreset PRESET = BankPresets.IRONMAN;

	@Test
	public void aSharedLayoutSurvivesTheRoundTripToAnotherPlayer()
	{
		BankLayoutPlan mine = BankLayoutPlan.defaultFor(PRESET)
			.withTagAt("food", 8)
			.withTagAt("runes", 3);

		String code = BankLayoutShareCode.encode("Maugor setup", mine);
		BankLayoutShareCode received = BankLayoutShareCode.decode(code).get();
		BankLayoutPlan theirs = BankLayoutPlan.parse(PRESET, received.getPlan());

		assertEquals("Maugor setup", received.getName());
		assertEquals(mine.getDestinations(), theirs.getDestinations());
	}

	@Test
	public void mainShareCodesPreservePresetIdentityAndKeepCurrentOrderFlags()
	{
		BankLayoutPlan mine = BankLayoutPlan.defaultFor(BankPresets.MAIN)
			.withTagAt("food", 8).withCurrentOrder(2, true).withCurrentOrder(7, true);
		String encoded = BankLayoutShareCode.encode("Main setup", mine, BankPresets.MAIN);
		BankLayoutShareCode decoded = BankLayoutShareCode.decode("  " + encoded + "\n").get();
		BankLayoutPlan received = BankLayoutPlan.parse(BankPresets.MAIN, decoded.getPlan());

		assertTrue(encoded.startsWith("BAv2~MAIN~"));
		assertEquals(BankPresetType.MAIN, decoded.getPresetType());
		assertEquals("Main setup", decoded.getName());
		assertEquals(mine.serialize(), received.serialize());
		assertTrue(received.keepsCurrentOrder(2));
		assertTrue(received.keepsCurrentOrder(7));
		assertFalse(received.keepsCurrentOrder(1));
	}

	@Test
	public void explicitIronmanEncodingRetainsTheExistingShareFormat()
	{
		BankLayoutPlan plan = BankLayoutPlan.defaultFor(PRESET).withCurrentOrder(1, true);
		String original = BankLayoutShareCode.encode("Ironman setup", plan);
		String explicit = BankLayoutShareCode.encode("Ironman setup", plan, PRESET);

		assertEquals(original, explicit);
		assertTrue(explicit.startsWith("BAv1~"));
		assertEquals(BankPresetType.IRONMAN, BankLayoutShareCode.decode(explicit).get().getPresetType());
	}

	@Test
	public void legacyShareCodesAlwaysIdentifyAsIronman()
	{
		BankLayoutShareCode legacy = BankLayoutShareCode.decode("BAv1~Old layout~currency|gear|food+potions").get();

		assertEquals(BankPresetType.IRONMAN, legacy.getPresetType());
		assertEquals("Old layout", legacy.getName());
		assertEquals("currency|gear|food+potions", legacy.getPlan());
	}

	@Test
	public void versionedCodesRejectMissingUnknownAndUnavailablePresets()
	{
		for (String malformed : new String[]{"BAv2", "BAv2~", "BAv2~MAIN", "BAv2~MAIN~name",
			"BAv2~~name~food|gear", "BAv2~Unknown~name~food|gear", "BAv2~PVM~name~food|gear",
			"BAv2~PVP~name~food|gear", "BAv2~SKILLER~name~food|gear", "BAv2~MAIN~name~",
			"BAv2~MAIN~name~   ", "BAv3~MAIN~name~food|gear"})
			assertFalse(malformed, BankLayoutShareCode.decode(malformed).isPresent());
	}

	@Test
	public void includedItemPositionsSurviveTheRoundTripAlongsideTheTagPlan()
	{
		BlueprintItemOrders items = BlueprintItemOrders.parse("v1|0:995,13204|3:563,560,555|r:995#0:4:currency:runes");
		for (BankPreset preset : new BankPreset[]{BankPresets.IRONMAN, BankPresets.MAIN})
		{
			BankLayoutPlan mine = BankLayoutPlan.defaultFor(preset).withTagAt("food", 8).withCurrentOrder(0, true);
			String encoded = BankLayoutShareCode.encode("Exact bank", mine, preset, items);
			BankLayoutShareCode decoded = BankLayoutShareCode.decode(" " + encoded + "\n").get();

			assertTrue(encoded, encoded.startsWith("BAv3~" + preset.getType().name() + "~"));
			assertEquals(preset.getType(), decoded.getPresetType());
			assertEquals("Exact bank", decoded.getName());
			assertEquals(mine.serialize(), BankLayoutPlan.parse(preset, decoded.getPlan()).serialize());
			assertTrue(BankLayoutPlan.parse(preset, decoded.getPlan()).keepsCurrentOrder(0));
			assertEquals(items.serialize(), decoded.getItemOrders().get().serialize());
		}
	}

	@Test
	public void codesWithoutItemPositionsKeepTheirExistingFormat()
	{
		BankLayoutPlan plan = BankLayoutPlan.defaultFor(BankPresets.MAIN).withCurrentOrder(2, true);
		BlueprintItemOrders future = BlueprintItemOrders.parse("v9|later");
		for (BlueprintItemOrders items : new BlueprintItemOrders[]{BlueprintItemOrders.EMPTY, future})
		{
			String encoded = BankLayoutShareCode.encode("Main setup", plan, BankPresets.MAIN, items);

			assertEquals(BankLayoutShareCode.encode("Main setup", plan, BankPresets.MAIN), encoded);
			assertFalse(BankLayoutShareCode.decode(encoded).get().getItemOrders().isPresent());
		}
		assertFalse(BankLayoutShareCode.decode("BAv1~Old layout~currency|gear").get().getItemOrders().isPresent());
	}

	@Test
	public void aPastedBlueprintExportImportsThroughItsClosingShareCode()
	{
		BankLayoutPlan plan = BankLayoutPlan.defaultFor(PRESET).withCurrentOrder(1, true);
		BlueprintItemOrders items = BlueprintItemOrders.parse("v1|0:995,13204");
		String code = BankLayoutShareCode.encode("My bank", plan, PRESET, items);
		String export = "Bank Architect blueprint export\nPreset: Ironman\nColumns: 8\n\n"
			+ "TAB 1 | placement=MAIN | key=currency | name=Currency | items=2\n"
			+ "row=1 col=1 slot=1 | id=995 | name=Coins | quantity=1000\n\n"
			+ BankLayoutShareCode.EXPORT_LABEL + code + "\n";

		// A single-line input field turns the export's newlines into spaces.
		for (String pasted : new String[]{export, export.replace('\n', ' ')})
		{
			BankLayoutShareCode decoded = BankLayoutShareCode.decode(pasted).get();
			assertEquals("My bank", decoded.getName());
			assertEquals(plan.serialize(), BankLayoutPlan.parse(PRESET, decoded.getPlan()).serialize());
			assertEquals(items.serialize(), decoded.getItemOrders().get().serialize());
		}
		String name = "Share code: BAv example";
		assertEquals(name, BankLayoutShareCode.decode(export.replace("My bank", name)).get().getName());
		assertFalse(BankLayoutShareCode.decode(export.substring(0, export.indexOf(BankLayoutShareCode.EXPORT_LABEL))).isPresent());
	}

	@Test
	public void damagedOrdersCannotBePartiallyImported()
	{
		String plan = BankLayoutPlan.defaultFor(PRESET).serialize();
		String prefix = "BAv3~IRONMAN~Mine~" + plan + "~";
		for (String tail : new String[]{"bad", "1:123,broken", "0:42", "1:-1",
			"r:042#0:1:gear:gear", "r:42#00:1:gear:gear",
			"r:" + net.runelite.api.gameval.ItemID.BANK_FILLER + "#0:1:gear:gear",
			"r:42#0:11:gear:gear", "c:42#0:1:gear:unknown", "r:42#0:1:gear:gear|r:42#0:2:gear:gear"})
			assertFalse(tail, BankLayoutShareCode.decode(prefix + "v1|0:995|" + tail).isPresent());
		assertFalse(BankLayoutShareCode.decode(prefix.replace(plan, "unknown|" + plan) + "v1|0:995").isPresent());
		assertFalse(BankLayoutShareCode.decode(prefix + "v1|0:" + "995,".repeat(50000) + "995").isPresent());
	}

	@Test
	public void itemPositionCodesRejectMissingOrUnreadableParts()
	{
		for (String malformed : new String[]{"BAv3", "BAv3~", "BAv3~MAIN~name~food|gear~",
			"BAv3~MAIN~name~food|gear~v9|0:995", "BAv3~MAIN~name~food|gear~v1|bad", "BAv3~MAIN~v1|0:995",
			"BAv3~Unknown~name~food|gear~v1|0:995", "BAv3~MAIN~name~~v1|0:995", "BAv3~MAIN~name~~keep"})
			assertFalse(malformed, BankLayoutShareCode.decode(malformed).isPresent());
	}

	@Test
	public void pastedTextWithSurroundingWhitespaceStillDecodes()
	{
		String code = BankLayoutShareCode.encode("Setup", BankLayoutPlan.defaultFor(PRESET));

		assertTrue(BankLayoutShareCode.decode("  " + code + "\n").isPresent());
	}

	@Test
	public void textThatIsNotAShareCodeIsRefusedRatherThanGuessedAt()
	{
		assertFalse(BankLayoutShareCode.decode(null).isPresent());
		assertFalse(BankLayoutShareCode.decode("").isPresent());
		assertFalse(BankLayoutShareCode.decode("hello there").isPresent());
		assertFalse(BankLayoutShareCode.decode("BAv1~name").isPresent());
		assertFalse(BankLayoutShareCode.decode("BAv1~name~").isPresent());
	}

	@Test
	public void aNameCannotCarryTheSeparatorsThatWouldSplitTheCode()
	{
		BankLayoutPlan plan = BankLayoutPlan.defaultFor(PRESET);

		Optional<BankLayoutShareCode> decoded =
			BankLayoutShareCode.decode(BankLayoutShareCode.encode("od~d|na+me;setup", plan));

		assertTrue(decoded.isPresent());
		assertEquals("od d na me setup", decoded.get().getName());
	}

	@Test
	public void aBlankNameBecomesSomethingTheReceiverCanRead()
	{
		assertEquals("Shared layout", BankLayoutShareCode.sanitize("   "));
		assertEquals("Shared layout", BankLayoutShareCode.sanitize(null));
	}

	@Test
	public void thereIsAlwaysABundledProfileToFallBackOn()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "");

		assertEquals(BankLayoutProfiles.DEFAULT_NAME, profiles.names().get(0));
		assertTrue(profiles.isDefaultActive());
		assertEquals("", profiles.activePlan());
	}

	@Test
	public void savingAProfileMakesItTheOneInUseAndSurvivesReload()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile("Skiller", "potions|gear");

		BankLayoutProfiles reloaded =
			BankLayoutProfiles.parse(profiles.serialize(), profiles.getActiveName());

		assertEquals("Skiller", reloaded.getActiveName());
		assertEquals("potions|gear", reloaded.activePlan());
		assertEquals(2, reloaded.names().size());
	}

	@Test
	public void thebundledProfileCannotBeOverwrittenOrRemoved()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile(BankLayoutProfiles.DEFAULT_NAME, "potions|gear");

		assertNotEquals(BankLayoutProfiles.DEFAULT_NAME, profiles.getActiveName());
		assertEquals("", profiles.planFor(BankLayoutProfiles.DEFAULT_NAME));

		BankLayoutProfiles afterRemoval = profiles.without(BankLayoutProfiles.DEFAULT_NAME);
		assertTrue(afterRemoval.names().contains(BankLayoutProfiles.DEFAULT_NAME));
	}

	@Test
	public void removingTheProfileInUseFallsBackToTheBundledOne()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile("Skiller", "potions|gear");

		BankLayoutProfiles removed = profiles.without("Skiller");

		assertTrue(removed.isDefaultActive());
		assertFalse(removed.names().contains("Skiller"));
	}

	@Test
	public void animportNeverOverwritesALayoutTheplayerAlreadyHas()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile("Skiller", "potions|gear");

		assertEquals("Skiller 2", profiles.freeName("Skiller"));
		assertEquals("Pvm", profiles.freeName("Pvm"));
	}

	@Test
	public void importingAMaximumLengthNamePreservesBothPlansAfterReload()
	{
		String originalName = "1234567890123456789012345678901234567890";
		String originalPlan = BankLayoutPlan.defaultFor(PRESET).withTagAt("food", 8).serialize();
		String importedPlan = BankLayoutPlan.defaultFor(PRESET).withTagAt("food", 3).serialize();
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile(originalName, originalPlan);
		String importedName = profiles.freeName(originalName);

		assertTrue(importedName.length() <= 40);
		assertNotEquals(originalName, importedName);
		assertEquals(importedName, BankLayoutShareCode.sanitize(importedName));
		assertEquals(importedName, BankLayoutProfiles.freeName(originalName, profiles.names()));
		profiles = profiles.withProfile(importedName, importedPlan);
		BankLayoutProfiles reloaded = BankLayoutProfiles.parse(profiles.serialize(), profiles.getActiveName());

		assertEquals(3, reloaded.names().size());
		assertEquals(originalPlan, reloaded.planFor(originalName));
		assertEquals(importedPlan, reloaded.activePlan());
		assertEquals(importedName, reloaded.getActiveName());
	}

	@Test
	public void twoDigitSuffixesAlsoFitAndCheckTheirFinalStoredName()
	{
		String wanted = "1234567890123456789012345678901234567890";
		List<String> existing = new ArrayList<>();
		existing.add(wanted);
		for (int suffix = 2; suffix <= 9; suffix++)
		{
			existing.add(wanted.substring(0, 38) + " " + suffix);
		}
		String freeName = BankLayoutProfiles.freeName(wanted, existing);

		assertEquals(wanted.substring(0, 37) + " 10", freeName);
		assertEquals(freeName, BankLayoutShareCode.sanitize(freeName));
		assertFalse(existing.contains(freeName));
	}

	@Test
	public void aSemicolonInAProfileNameCannotBreakItsActivePlanOnReload()
	{
		String plan = BankLayoutPlan.defaultFor(PRESET).withTagAt("gear", 8).serialize();
		String name = BankLayoutShareCode.sanitize("Raid; prep");
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "")
			.withProfile("Raid; prep", plan);
		BankLayoutProfiles reloaded = BankLayoutProfiles.parse(profiles.serialize(), profiles.getActiveName());

		assertFalse(name.contains(";"));
		assertEquals(name + " 2", BankLayoutProfiles.freeName("Raid; prep", profiles.names()));
		assertEquals(name, profiles.getActiveName());
		assertEquals(name, reloaded.getActiveName());
		assertEquals(plan, reloaded.activePlan());
		assertEquals(2, reloaded.names().size());
	}

	@Test
	public void aLegacyActiveSemicolonNameIsRecoveredWithoutLosingOtherProfiles()
	{
		String oldName = "Raid; prep";
		String plan = BankLayoutPlan.defaultFor(PRESET).withTagAt("gear", 8).serialize();
		BankLayoutProfiles recovered = BankLayoutProfiles.parse(
			"Skiller~original;" + oldName + "~" + plan + ";Bossing~other", oldName);
		String recoveredName = BankLayoutShareCode.sanitize(oldName);

		assertEquals("Raid  prep", recoveredName);
		assertEquals(recoveredName, recovered.getActiveName());
		assertEquals(plan, recovered.activePlan());
		assertEquals("original", recovered.planFor("Skiller"));
		assertEquals("other", recovered.planFor("Bossing"));
		assertEquals(4, recovered.names().size());
		BankLayoutProfiles reloaded = BankLayoutProfiles.parse(recovered.serialize(), recovered.getActiveName());
		assertEquals(recovered.names(), reloaded.names());
		assertEquals(recoveredName, reloaded.getActiveName());
		assertEquals(plan, reloaded.activePlan());
	}

	@Test
	public void aMalformedStoredEntryIsSkippedWithoutLosingTheRest()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse(
			"broken;Skiller~potions|gear;alsobroken~", "Skiller");

		assertEquals(2, profiles.names().size());
		assertEquals("Skiller", profiles.getActiveName());
	}

	@Test
	public void anUnknownActiveNameFallsBackToTheBundledProfile()
	{
		BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "Gone");

		assertTrue(profiles.isDefaultActive());
	}
}

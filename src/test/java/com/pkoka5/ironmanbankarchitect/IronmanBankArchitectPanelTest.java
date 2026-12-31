package com.pkoka5.ironmanbankarchitect;

import com.pkoka5.ironmanbankarchitect.organize.PreviewFixtureBuilder;
import com.pkoka5.ironmanbankarchitect.organize.BlueprintItemOrders;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pkoka5.ironmanbankarchitect.analysis.BankAnalysisStatus;
import com.pkoka5.ironmanbankarchitect.bank.BankItemSnapshot;
import com.pkoka5.ironmanbankarchitect.bank.BankSnapshot;
import com.pkoka5.ironmanbankarchitect.catalog.BankCatalogSummarizer;
import com.pkoka5.ironmanbankarchitect.catalog.StaticItemCatalog;
import com.pkoka5.ironmanbankarchitect.guide.BankGuideController;
import com.pkoka5.ironmanbankarchitect.organize.BankOrganizationPreviewBuilder;
import com.pkoka5.ironmanbankarchitect.organize.BankLayoutOptions;
import com.pkoka5.ironmanbankarchitect.organize.AlchMode;
import com.pkoka5.ironmanbankarchitect.organize.TabOrder;
import com.pkoka5.ironmanbankarchitect.organize.BankLayoutPlan;
import com.pkoka5.ironmanbankarchitect.organize.BankLayoutProfiles;
import com.pkoka5.ironmanbankarchitect.organize.BankOrganizationPreview;
import com.pkoka5.ironmanbankarchitect.organize.BankPresets;
import com.pkoka5.ironmanbankarchitect.organize.BankTags;
import com.pkoka5.ironmanbankarchitect.organize.CategoryOverrideSource;
import com.pkoka5.ironmanbankarchitect.organize.GearLayout;
import com.pkoka5.ironmanbankarchitect.organize.GearStatsSource;
import com.pkoka5.ironmanbankarchitect.organize.ItemValueSource;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class IronmanBankArchitectPanelTest
{
	@Test public void cleanupGuidanceExplainsClueAndQuestConditionsEvenAfterManualAssignment()
	{
		com.pkoka5.ironmanbankarchitect.catalog.ItemCatalog catalog =
			com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT;
		String clue = IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			catalog.describeOrUnknown(4310), 1).withLayoutTag("cleanup"));
		assertTrue(clue.contains("Keep for clues"));
		assertTrue(clue.contains("matching STASH unit and full set"));
		assertTrue(clue.contains("Review placement is not a recommendation to discard."));
		String quest = IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			catalog.describeOrUnknown(2961), 1).withLayoutTag("frequently-used"));
		assertTrue(quest.contains("Placement: Frequently Used"));
		assertTrue(quest.contains("Check current and later quest uses before removing."));
		String unknown = IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			999999, "Unreviewed object", 1));
		assertTrue(unknown.contains("not a recommendation to discard"));
		assertFalse(unknown.contains("Keep for clues"));
		assertFalse(unknown.contains("STASH"));
		String storedOutfit = IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			catalog.describeOrUnknown(7594), 1).withLayoutTag("cosmetics"));
		assertTrue(storedOutfit.contains("Requires a costume room and fancy dress box."));
		assertTrue(storedOutfit.contains("UIM: store the full outfit before retrieving pieces."));
		assertFalse(IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			catalog.describeOrUnknown(19912), 1)).contains("fancy dress box"));
	}

	@Test public void storageTooltipsRemainConditionalAndDoNotChangeChosenPlacement()
	{
		com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem rake = new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT.describeOrUnknown(5341), 1)
			.withLayoutTag("frequently-used");
		String tooltip = IronmanBankArchitectPanel.itemTooltip(rake);
		assertTrue(tooltip.contains("Placement: Frequently Used"));
		assertTrue(tooltip.contains("storage option tool leprechaun"));
		assertTrue(tooltip.contains("Storage is optional; check access and capacity."));
		assertFalse(IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT.describeOrUnknown(22398), 1))
			.contains("Storage is optional"));
	}

	@Test public void itemTooltipsSeparateKnownUsesFromChosenPlacement() throws Exception
	{
		com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem robe = new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT.describeOrUnknown(4300), 1)
			.withLayoutTag("frequently-used");
		String tooltip = IronmanBankArchitectPanel.itemTooltip(robe);
		assertTrue(tooltip.contains("Placement: Frequently Used"));
		assertTrue(tooltip.contains("Uses: thieving utility, quest use, clue required"));
		assertFalse(tooltip.contains("thieving-utility"));
		String helm = IronmanBankArchitectPanel.itemTooltip(new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
			com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT.describeOrUnknown(19687), 1));
		assertFalse(helm.contains("warm clothing"));
		String unusualName = IronmanBankArchitectPanel.itemTooltip(
			new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(999999, "<b>A & B</b>", 1));
		assertTrue(unusualName.contains("&lt;b&gt;A &amp; B&lt;/b&gt;"));
		SwingUtilities.invokeAndWait(() -> {
			try {
			for (String[] sample : new String[][] {
				{"item-usage-tooltip", tooltip},
				{"storage-conditions-tooltip", IronmanBankArchitectPanel.itemTooltip(
					new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(
						com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog.DEFAULT.describeOrUnknown(7594), 1)
						.withLayoutTag("cosmetics"))},
				{"cleanup-review-tooltip", IronmanBankArchitectPanel.itemTooltip(
					new com.pkoka5.ironmanbankarchitect.organize.BankPreviewItem(999999, "Unreviewed object", 1))}})
			{
				JLabel cell = new JLabel();
				cell.setToolTipText(sample[1]);
				javax.swing.JToolTip tip = cell.createToolTip();
				tip.setTipText(sample[1]);
				tip.setSize(tip.getPreferredSize());
				java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(tip.getWidth(), tip.getHeight(),
					java.awt.image.BufferedImage.TYPE_INT_ARGB);
				java.awt.Graphics2D graphics = image.createGraphics();
				tip.paint(graphics);
				graphics.dispose();
				Files.createDirectories(Paths.get("build/reports/ui"));
				javax.imageio.ImageIO.write(image, "png", Paths.get("build/reports/ui/" + sample[0] + ".png").toFile());
			}
			} catch (java.io.IOException ex) { throw new RuntimeException(ex); }
		});
	}

	@Test
	public void analyzeButtonRunsCallback()
	{
		AtomicInteger calls = new AtomicInteger();
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(
			new BankGuideController(),
			calls::incrementAndGet
		);

		panel.analyzeButton.doClick();

		assertEquals(1, calls.get());
		panel.shutdown();
	}

	@Test
	public void panelRendersCompactBankScanOverviewFromCatalogSummary()
	{
		BankGuideController controller = new BankGuideController();
		BankSnapshot snapshot = new BankSnapshot(Arrays.asList(
			new BankItemSnapshot(5297, 1, 0),
			new BankItemSnapshot(209, 1, 1),
			new BankItemSnapshot(999999, 1, 2)
		));
		controller.publishBankAnalysis(success(snapshot));

		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});
		panel.analyzeButton.doClick();

		String labelText = panel.catalogSummaryLabel.getText();
		assertTrue(labelText.contains("Bank Scan Overview"));
		assertTrue(labelText.contains("Recognized item IDs: 2"));
		assertTrue(labelText.contains("Unrecognized IDs: 1"));
		assertFalse(labelText.contains("Categories:"));
		assertTrue(panel.organizationPreviewLabel.getText().contains("Blueprint ready"));
		assertTrue(panel.organizationPreviewLabel.getText().contains("3 item IDs sorted"));

		panel.shutdown();
	}

	@Test
	public void panelFramesWholeBankOrganizationAsPrimaryFlow()
	{
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(
			new BankGuideController(),
			() -> {});

		String panelText = String.join("\n", collectLabelText(panel));

		assertEquals("Ironman", panel.presetChooser.getSelectedItem());
		assertEquals(2, panel.presetChooser.getItemCount());
		assertTrue(panelText.contains("Analyze Bank"));
		assertTrue(panelText.contains("Analyze your bank, then open the blueprint."));
		assertTrue(panelText.contains("Guided mode highlights one manual bank action"));
		assertTrue(panelText.contains("in Swap or Insert mode"));
		assertTrue(panelText.contains("Guides tab creation and item order"));
		assertTrue(panelText.contains("Every move stays manual"));
		assertTrue(panel.guideProgressLabel.getText().contains("Analyze your bank"));
		assertFalse(panelText.contains("Advanced preview block"));
		assertFalse(panelText.contains("Owned:"));
		assertFalse(panelText.contains("Missing:"));

		panel.shutdown();
	}

	@Test
	public void restingPanelShowsTheDestinationGridAndKeepsProseFolded()
	{
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(
			new BankGuideController(),
			() -> {});

		// One cell per blueprint destination, and the prose starts out of sight.
		assertEquals(10, panel.destinationCells.size());
		assertFalse("details must start folded", panel.detailsPanel.isVisible());
		assertTrue("the summary lives inside the folded details",
			isInside(panel.detailsPanel, panel.catalogSummaryLabel));
		assertTrue(isInside(panel.detailsPanel, panel.organizationPreviewLabel));
		assertTrue(isInside(panel.detailsPanel, panel.resetOverridesButton));

		// Without a scan every cell is empty, so no count is painted.
		for (IronmanBankArchitectPanel.DestinationCell cell : panel.destinationCells)
		{
			assertEquals("", cell.count);
		}

		panel.shutdown();
	}

	@Test
	public void aScanFillsEveryDestinationCellThatHasItems()
	{
		BankGuideController controller = new BankGuideController();
		BankSnapshot snapshot = new BankSnapshot(Arrays.asList(
			new BankItemSnapshot(5297, 1, 0),
			new BankItemSnapshot(209, 1, 1),
			new BankItemSnapshot(999999, 1, 2)
		));
		controller.publishBankAnalysis(success(snapshot));

		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});
		panel.analyzeButton.doClick();

		// Herblore holds the two seeds, cleanup review holds the unknown item.
		assertEquals("2", panel.destinationCells.get(3).count);
		assertEquals("1", panel.destinationCells.get(9).count);
		assertEquals("", panel.destinationCells.get(1).count);

		panel.shutdown();
	}

	@Test
	public void categoryCorrectionCardTracksAssignModeAndRecordedCount()
	{
		BankGuideController controller = new BankGuideController();
		boolean[] reset = {false};
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {},
			(item, label) -> {}, () -> reset[0] = true);

		// The switch carries its state in the tooltip, not in a flipping label.
		assertEquals("Assign categories", panel.assignCategoriesButton.getToolTipText());
		assertTrue(panel.categoryOverrideLabel.getText().contains("No category corrections"));
		assertFalse(panel.resetOverridesButton.isEnabled());

		panel.assignCategoriesButton.doClick();
		assertTrue(controller.isCategoryAssignMode());
		assertTrue(panel.assignCategoriesButton.getToolTipText().contains("right-click"));
		assertTrue(panel.categoryOverrideLabel.getText().contains("Right-click a bank item"));

		controller.publishCategoryOverrideCount(2);
		panel.assignCategoriesButton.doClick();
		assertFalse(controller.isCategoryAssignMode());
		assertTrue(panel.categoryOverrideLabel.getText().contains("2 items are corrected"));
		assertTrue(panel.resetOverridesButton.isEnabled());

		panel.resetOverridesButton.doClick();
		assertTrue(reset[0]);
		panel.shutdown();
	}

	@Test
	public void organizationPreviewDoesNotRenderPrototypeMatchDetails()
	{
		BankGuideController controller = new BankGuideController();
		BankSnapshot snapshot = new BankSnapshot(Arrays.asList(
			new BankItemSnapshot(5297, 1, 0),
			new BankItemSnapshot(209, 1, 1),
			new BankItemSnapshot(999999, 1, 2)
		));
		controller.publishBankAnalysis(success(snapshot));

		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});
		panel.analyzeButton.doClick();

		String panelText = String.join("\n", collectLabelText(panel));
		assertTrue(panel.catalogSummaryLabel.getText().contains("Bank Scan Overview"));
		assertTrue(panel.organizationPreviewLabel.getText().contains("Blueprint ready"));
		assertFalse(panel.organizationPreviewLabel.getText().contains("Irit seed"));
		assertFalse(panelText.contains("Owned:"));
		assertFalse(panelText.contains("Missing:"));

		panel.shutdown();
	}

	@Test
	public void guideProgressBarOnlyShowsWithAMeaningfulPercent()
	{
		BankGuideController controller = new BankGuideController();
		BankSnapshot snapshot = new BankSnapshot(Arrays.asList(new BankItemSnapshot(5297, 1, 0)));
		controller.publishBankAnalysis(success(snapshot));
		controller.setBankOpen(true);
		controller.toggleGuide();
		controller.publishGuideProgress("Sorting", 42);

		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});

		assertTrue(panel.guideProgressBar.isVisible());
		assertEquals(42, panel.guideProgressBar.getPercentage());
		panel.shutdown();
	}

	@Test
	public void guideProgressBarStaysHiddenWithoutGuidance()
	{
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(
			new BankGuideController(), () -> {});

		assertFalse(panel.guideProgressBar.isVisible());
		panel.shutdown();
	}

	@Test
	public void failedAnalysisReplacesBothOutputsWithTheGenericFailure()
	{
		BankGuideController controller = new BankGuideController();
		controller.publishBankAnalysis(BankAnalysisStatus.failed());
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});

		assertTrue(panel.catalogSummaryLabel.getText().contains(BankAnalysisStatus.FAILED_TEXT));
		assertTrue(panel.organizationPreviewLabel.getText().contains(BankAnalysisStatus.FAILED_TEXT));
		assertFalse(panel.showBankButton.isEnabled());

		panel.shutdown();
	}

	@Test public void savedProposalRecoveryRemainsReachableAfterFailedAnalysis() throws Exception
	{
		String[] stored={"BAkeep99|future-data"};
		BankLayoutModel model=new TestBankLayoutModel() {
			@Override public com.pkoka5.ironmanbankarchitect.organize.BankPreset preset() { return BankPresets.IRONMAN; }
			@Override public BankLayoutPlan plan() { return BankLayoutPlan.defaultFor(preset()); }
			@Override public void save(BankLayoutPlan plan) { }
			@Override public String acceptedBlueprint() { return stored[0]; }
		};
		BankGuideController controller=new BankGuideController();
		controller.publishBankAnalysis(BankAnalysisStatus.failed());
		IronmanBankArchitectPanel panel=TestBankLayoutModel.panel(controller,()->{},(item,label)->{},()->{},model);
		try {
			panel.tabOrderButton.doClick();
			java.lang.reflect.Field field=IronmanBankArchitectPanel.class.getDeclaredField("forgetBlueprintButton");
			field.setAccessible(true);javax.swing.JButton forget=(javax.swing.JButton)field.get(panel);
			assertTrue(forget.isVisible());assertTrue(forget.isEnabled());assertFalse(panel.showBankButton.isEnabled());
			panel.setSize(225,800);layoutTree(panel);
			java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(225,800,java.awt.image.BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D graphics=image.createGraphics();panel.paint(graphics);graphics.dispose();
			Files.createDirectories(Paths.get("build/reports/blueprint-recovery"));
			javax.imageio.ImageIO.write(image,"png",Paths.get("build/reports/blueprint-recovery/failed-analysis-225.png").toFile());
			stored[0]="";panel.refreshSettings();assertFalse(forget.isVisible());
		} finally { panel.shutdown(); }
	}

	@Test
	public void sidebarCardsAndButtonsStayInsideTheVisibleViewport()
	{
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(
			new BankGuideController(), () -> {});
		panel.setSize(225, 400);
		layoutTree(panel);

		JScrollPane scrollPane = findScrollPane(panel);
		int viewportWidth = scrollPane.getViewport().getWidth();
		assertTrue("content preferred width "
			+ scrollPane.getViewport().getView().getPreferredSize().width
			+ " exceeds viewport " + viewportWidth,
			scrollPane.getViewport().getView().getPreferredSize().width <= viewportWidth);

		Rectangle analyzeBounds = SwingUtilities.convertRectangle(
			panel.analyzeButton.getParent(), panel.analyzeButton.getBounds(),
			scrollPane.getViewport());
		Rectangle showBankBounds = SwingUtilities.convertRectangle(
			panel.showBankButton.getParent(), panel.showBankButton.getBounds(),
			scrollPane.getViewport());
		assertTrue(analyzeBounds.x >= 0
			&& analyzeBounds.x + analyzeBounds.width <= viewportWidth);
		assertTrue(showBankBounds.x >= 0
			&& showBankBounds.x + showBankBounds.width <= viewportWidth);
		java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(225, 400,
			java.awt.image.BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D graphics = image.createGraphics();
		panel.paint(graphics);
		graphics.dispose();
		try
		{
			Files.createDirectories(Paths.get("build/reports/ui"));
			javax.imageio.ImageIO.write(image, "png", Paths.get("build/reports/ui/sidebar.png").toFile());
			panel.setSize(225, 800);
			layoutTree(panel);
			image = new java.awt.image.BufferedImage(225, 800,
				java.awt.image.BufferedImage.TYPE_INT_ARGB);
			graphics = image.createGraphics();
			panel.paint(graphics);
			graphics.dispose();
			javax.imageio.ImageIO.write(image, "png", Paths.get("build/reports/ui/sidebar-tall.png").toFile());
		}
		catch (java.io.IOException ex) { throw new RuntimeException(ex); }
		panel.shutdown();
	}

	@Test public void mouseWheelScrollsTheMountedSidebarWithoutMovingItsHeaderOrChangingPreset() throws Exception
	{
		javax.swing.LookAndFeel previous=javax.swing.UIManager.getLookAndFeel();
		try {
			for (javax.swing.LookAndFeel theme : new javax.swing.LookAndFeel[]{previous,new net.runelite.client.ui.laf.RuneLiteLAF()})
			{
				javax.swing.UIManager.setLookAndFeel(theme);
				SwingUtilities.invokeAndWait(() -> {
					IronmanBankArchitectPanel panel=TestBankLayoutModel.panel(new BankGuideController(),()->{});
					try {
						panel.tabOrderButton.doClick();
						JPanel mounted=panel.getWrappedPanel(); mounted.setSize(225,400);layoutTree(mounted);
						JScrollPane scroll=findScrollPane(panel);
						javax.swing.JScrollBar bar=scroll.getVerticalScrollBar();
						assertTrue("The visible sidebar must own a scrollable viewport",bar.getMaximum()>bar.getVisibleAmount());
						Rectangle heading=SwingUtilities.convertRectangle(panel.presetChooser.getParent(),panel.presetChooser.getBounds(),mounted);
						Object preset=panel.presetChooser.getSelectedItem();
						scroll.dispatchEvent(new java.awt.event.MouseWheelEvent(scroll,java.awt.event.MouseEvent.MOUSE_WHEEL,
							1L,0,40,40,0,false,java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL,3,1));
						assertTrue("A wheel notch must move readable content, not only a few pixels",bar.getValue()>=16);
						int after=bar.getValue();
						scroll.dispatchEvent(new java.awt.event.MouseWheelEvent(scroll,java.awt.event.MouseEvent.MOUSE_WHEEL,
							2L,0,40,40,0,false,java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL,3,-1));
						assertTrue(bar.getValue()<after);
						assertEquals(preset,panel.presetChooser.getSelectedItem());
						assertEquals(heading,SwingUtilities.convertRectangle(panel.presetChooser.getParent(),panel.presetChooser.getBounds(),mounted));
					} finally { panel.shutdown(); }
				});
			}
		} finally { javax.swing.UIManager.setLookAndFeel(previous); }
	}

	@Test
	public void panelSourceHasNoRuneLiteClientApiImports() throws Exception
	{
		String source = new String(Files.readAllBytes(Paths.get("src/main/java/com/pkoka5/ironmanbankarchitect/IronmanBankArchitectPanel.java")), StandardCharsets.UTF_8);

		assertFalse(source.contains("net.runelite.api.Client"));
		assertFalse(source.contains("net.runelite.api.widgets.Widget"));
		assertFalse(source.contains("InventoryID"));
		assertFalse(source.contains("ItemContainer"));
		assertFalse(source.contains("ItemManager"));
		assertFalse(source.contains("net.runelite.api."));
	}

	private static boolean isInside(Container container, Component target)
	{
		for (Component component : container.getComponents())
		{
			if (component == target
				|| component instanceof Container && isInside((Container) component, target))
			{
				return true;
			}
		}
		return false;
	}

	private static BankAnalysisStatus success(BankSnapshot snapshot)
	{
		return BankAnalysisStatus.success(
			BankCatalogSummarizer.summarize(snapshot, StaticItemCatalog.INSTANCE),
			PreviewFixtureBuilder.build(snapshot, StaticItemCatalog.INSTANCE,
				BankPresets.IRONMAN));
	}

	private static BankAnalysisStatus successWithCounts(BankSnapshot snapshot)
	{
		return BankAnalysisStatus.success(
			BankCatalogSummarizer.summarize(snapshot, StaticItemCatalog.INSTANCE),
			PreviewFixtureBuilder.build(snapshot, StaticItemCatalog.INSTANCE,
				BankPresets.IRONMAN, GearStatsSource.NONE, ItemValueSource.NONE,
				CategoryOverrideSource.NONE, BankLayoutPlan.defaultFor(BankPresets.IRONMAN),
				BankLayoutOptions.DEFAULTS));
	}

	private static List<String> collectLabelText(Container container)
	{
		List<String> texts = new ArrayList<>();
		for (Component component : container.getComponents())
		{
			if (component instanceof JLabel)
			{
				texts.add(((JLabel) component).getText());
			}
			if (component instanceof AbstractButton)
			{
				texts.add(((AbstractButton) component).getText());
			}
			if (component instanceof Container)
			{
				texts.addAll(collectLabelText((Container) component));
			}
		}

		return texts;
	}

	private static String layoutTagText(IronmanBankArchitectPanel panel, String tagName)
	{
		for (String text : collectLabelText(panel.layoutRows))
		{
			if (text.contains(tagName))
			{
				return text;
			}
		}
		throw new AssertionError("missing layout row for " + tagName);
	}

	private static void layoutTree(Component component)
	{
		component.doLayout();
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				layoutTree(child);
			}
		}
	}

	/** A model backed by a plan in memory, standing in for the config. */
	private static final class RecordingLayoutModel extends TestBankLayoutModel
	{
		private BankLayoutPlan stored = BankLayoutPlan.defaultFor(BankPresets.IRONMAN);
		private int saves;

		@Override
		public com.pkoka5.ironmanbankarchitect.organize.BankPreset preset()
		{
			return BankPresets.IRONMAN;
		}

		@Override
		public BankLayoutPlan plan()
		{
			return stored;
		}

		@Override
		public void save(BankLayoutPlan plan)
		{
			stored = plan;
			saves++;
		}
	}

	private static IronmanBankArchitectPanel panelWith(BankLayoutModel model)
	{
		return TestBankLayoutModel.panel(
			new BankGuideController(), () -> {}, (item, label) -> {},
			() -> {}, model);
	}

	@Test
	public void layoutEditorStaysClosedUntilTheTabLayoutButtonIsPressed()
	{
		IronmanBankArchitectPanel panel = panelWith(new RecordingLayoutModel());

		assertTrue(panel.tabOrderButton.isEnabled());
		assertFalse(panel.isLayoutEditorVisible());

		panel.tabOrderButton.doClick();

		assertTrue(panel.isLayoutEditorVisible());
		panel.shutdown();
	}

	@Test
	public void openLayoutEditorRepopulatesCountsWhenAnalysisSucceeds()
	{
		BankGuideController controller = new BankGuideController();
		BankSnapshot snapshot = new BankSnapshot(Arrays.asList(
			new BankItemSnapshot(5297, 1, 0),
			new BankItemSnapshot(209, 1, 1),
			new BankItemSnapshot(999999, 1, 2)
		));
		BankAnalysisStatus successfulAnalysis = successWithCounts(snapshot);
		BankOrganizationPreview preview = successfulAnalysis.organizationPreview().get();
		Map.Entry<String, Integer> populatedTag = preview.getTagCounts().entrySet().stream()
			.filter(entry -> entry.getValue() > 0)
			.findFirst()
			.orElseThrow(AssertionError::new);
		String tagName = BankTags.byKey(populatedTag.getKey()).getName();
		controller.publishBankAnalysis(successfulAnalysis);
		IronmanBankArchitectPanel panel = TestBankLayoutModel.panel(controller, () -> {});
		panel.tabOrderButton.doClick();

		assertTrue(layoutTagText(panel, tagName).contains(">" + populatedTag.getValue() + " items<"));

		controller.publishBankAnalysis(BankAnalysisStatus.running());
		panel.analyzeButton.doClick();
		assertTrue(layoutTagText(panel, tagName).contains(">0 items<"));

		controller.publishBankAnalysis(successfulAnalysis);
		panel.analyzeButton.doClick();
		assertTrue(layoutTagText(panel, tagName).contains(">" + populatedTag.getValue() + " items<"));

		panel.shutdown();
	}

	/**
	 * The reported case: runes start in the main section and the player wants
	 * them on the combat gear tab, without teleports coming along.
	 */
	@Test
	public void oneTagLeavesItsBundleForAnotherTab()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();
		int gearTab = model.plan().destinationOf("gear");

		panel.moveTagTo("runes", gearTab);

		assertEquals(gearTab, model.plan().destinationOf("runes"));
		assertFalse(model.plan().getTagKeys(gearTab).contains("teleports"));
		assertEquals(1, model.saves);
		panel.shutdown();
	}

	@Test
	public void movingTheLastTagOffATabLeavesThatTabEmpty()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		for (String key : new ArrayList<>(
			model.plan().getTagKeys(BankLayoutPlan.MAIN_DESTINATION_INDEX)))
		{
			panel.moveTagTo(key, 4);
		}

		assertTrue(model.plan().getTagKeys(BankLayoutPlan.MAIN_DESTINATION_INDEX).isEmpty());
		panel.shutdown();
	}

	/** Taking a tag off a tab sends it to the fallback rather than nowhere. */
	@Test
	public void removingATagSendsItToTheFallbackTab()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		panel.removeFromTab("potions");

		assertEquals(model.plan().destinationOf(BankLayoutPlan.FALLBACK_TAG_KEY),
			model.plan().destinationOf("potions"));
		panel.shutdown();
	}

	@Test
	public void theFallbackTagAlwaysKeepsATab()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();
		int before = model.plan().destinationOf(BankLayoutPlan.FALLBACK_TAG_KEY);

		panel.removeFromTab(BankLayoutPlan.FALLBACK_TAG_KEY);

		assertEquals(before, model.plan().destinationOf(BankLayoutPlan.FALLBACK_TAG_KEY));
		assertEquals(0, model.saves);
		panel.shutdown();
	}

	/** Every tag keeps a home, so no items drop out of the blueprint. */
	@Test
	public void everyTagStillHasADestinationAfterAMove()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		panel.moveTagTo("gems", 2);
		panel.moveTagTo("food", 2);

		for (com.pkoka5.ironmanbankarchitect.organize.BankTag tag
			: com.pkoka5.ironmanbankarchitect.organize.BankTags.all())
		{
			if (com.pkoka5.ironmanbankarchitect.organize.BankTags.isOptional(tag.getKey())) continue;
			assertTrue(tag.getKey(), model.plan().destinationOf(tag.getKey()) >= 0);
		}
		panel.shutdown();
	}

	@Test
	public void everyTagGetsARowSoNoneIsUnreachable()
	{
		IronmanBankArchitectPanel panel = panelWith(new RecordingLayoutModel());
		panel.tabOrderButton.doClick();

		assertEquals(com.pkoka5.ironmanbankarchitect.organize.BankTags.all().stream()
			.filter(tag -> !com.pkoka5.ironmanbankarchitect.organize.BankTags.isOptional(tag.getKey())).count(),
			countRows(panel.layoutRows));
		panel.shutdown();
	}
	@Test
	public void optionalCombatStyleCanBeAddedThroughTheChooserAndMergedThroughItsRemoveControl() throws Exception
	{
		javax.swing.SwingUtilities.invokeAndWait(() -> {
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		try
		{
			panel.tabOrderButton.doClick();
			int before = countRows(panel.layoutRows);
			JComboBox<?> add = null;
			for (Component child : panel.layoutRows.getComponents())
				if (child instanceof JComboBox)
				{
					JComboBox<?> candidate = (JComboBox<?>) child;
					for (int index = 0; index < candidate.getItemCount(); index++)
						if ("Ranged Gear  (optional)".equals(candidate.getItemAt(index))) add = candidate;
				}
			assertNotNull("Inactive style is offered without occupying a default row", add);
			add.setSelectedItem("Ranged Gear  (optional)");
			assertTrue(model.plan().destinationOf("combat-ranged") >= 0);
			assertEquals(before + 1, countRows(panel.layoutRows));
			assertEquals(1, model.saves);
			boolean clicked = false;
			for (Component child : panel.layoutRows.getComponents())
				if (child instanceof Container)
				{
					List<AbstractButton> buttons = new ArrayList<>();
					collectButtons((Container) child, buttons);
					for (AbstractButton button : buttons)
						if (button.getToolTipText() != null && button.getToolTipText().startsWith("Merge this optional style"))
						{
							button.doClick(); clicked = true;
						}
				}
			assertTrue(clicked);
			assertEquals(-1, model.plan().destinationOf("combat-ranged"));
			assertEquals(before, countRows(panel.layoutRows));
			assertEquals(2, model.saves);
			assertTrue(model.plan().isDefault(BankPresets.IRONMAN));
		}
		finally { panel.shutdown(); }
		});
	}

	/**
	 * The move instructions call the first real tab "blueprint tab 1", so the
	 * layout screen has to as well. Numbering the main section as tab one would
	 * have the two halves of the plugin name the same tab differently.
	 */
	@Test
	public void tabsAreNumberedFromTheFirstRealTabNotFromTheMainSection()
	{
		IronmanBankArchitectPanel panel = panelWith(new RecordingLayoutModel());
		panel.tabOrderButton.doClick();

		panel.selectDestination(BankLayoutPlan.MAIN_DESTINATION_INDEX);
		assertTrue(destinationText(panel, BankLayoutPlan.MAIN_DESTINATION_INDEX).startsWith("Main section"));

		panel.selectDestination(3);
		String heading = destinationText(panel, 3);
		assertTrue(heading, heading.startsWith("Tab 3"));
		assertFalse(heading, heading.contains("Tab 4"));
		panel.shutdown();
	}

	/** The visible destination section names the categories placed on that tab. */
	@Test
	public void theVisibleSectionSpellsOutWhichCategoriesAreOnTheShownTab()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();
		int storage = model.plan().destinationOf(BankLayoutPlan.FALLBACK_TAG_KEY);

		panel.moveTagTo("cosmetics", storage);
		panel.selectDestination(storage);

		String heading = destinationText(panel, storage);
		assertTrue(heading, heading.contains(
			com.pkoka5.ironmanbankarchitect.organize.BankTags.byKey("cosmetics").getName()));
		assertTrue(heading, heading.contains(
			com.pkoka5.ironmanbankarchitect.organize.BankTags.byKey(
				BankLayoutPlan.FALLBACK_TAG_KEY).getName()));
		panel.shutdown();
	}

	/** The list is organised tab first: a heading per destination, then its categories. */
	@Test
	public void theListIsGroupedByTabWithAHeadingForEveryDestination()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		List<String> headings = new ArrayList<>();
		for (Component child : panel.layoutRows.getComponents())
		{
			String heading = headerText(child);
			if (heading != null) headings.add(heading);
		}

		assertTrue(headings.toString(), headings.get(0).startsWith("Main section"));
		for (int tab = 1; tab < BankLayoutPlan.DESTINATION_COUNT; tab++)
		{
			final String expected = "Tab " + tab;
			boolean found = false;
			for (String heading : headings)
			{
				found = found || heading.startsWith(expected);
			}
			assertTrue(expected + " missing from " + headings, found);
		}
		panel.shutdown();
	}

	/** An emptied tab keeps its heading, so the player can see it is empty on purpose. */
	@Test
	public void anEmptiedTabIsStillListedAsEmpty()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		for (String key : new ArrayList<>(
			model.plan().getTagKeys(BankLayoutPlan.MAIN_DESTINATION_INDEX)))
		{
			panel.moveTagTo(key, 4);
		}

		boolean sawEmptyNote = false;
		for (Component child : panel.layoutRows.getComponents())
		{
			sawEmptyNote = sawEmptyNote || (child instanceof JLabel
				&& ((JLabel) child).getText().startsWith("Empty"));
		}
		assertTrue(sawEmptyNote);
		panel.shutdown();
	}

	/**
	 * A vertical BoxLayout centres anything narrower than the widest child, so a
	 * single row that asks to be wide staggers the whole column to the right and
	 * pushes the buttons out of view. Every child must share one left edge.
	 */
	@Test
	public void everyRowInTheEditorSharesOneLeftEdgeAndOneWidth()
	{
		IronmanBankArchitectPanel panel = panelWith(new RecordingLayoutModel());
		panel.tabOrderButton.doClick();

		int width = -1;
		for (Component child : panel.layoutRows.getComponents())
		{
			if (child instanceof Box.Filler)
			{
				continue;
			}
			assertEquals(child.getClass().getName(),
				Component.LEFT_ALIGNMENT, ((JComponent) child).getAlignmentX(), 0.001);
			int preferred = child.getPreferredSize().width;
			if (width < 0)
			{
				width = preferred;
			}
			assertEquals(child.getClass().getName(), width, preferred);
		}
		panel.shutdown();
	}

	/** Every tag needs a way off its tab, and the fallback needs it refused. */
	@Test
	public void everyTagRowCarriesARemoveButton()
	{
		RecordingLayoutModel model = new RecordingLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		int rows = 0;
		int enabledRemovals = 0;
		for (Component child : panel.layoutRows.getComponents())
		{
			if (!(child instanceof JPanel) || headerText(child) != null)
			{
				continue;
			}
			rows++;
			List<AbstractButton> buttons = new ArrayList<>();
			collectButtons((Container) child, buttons);
			assertEquals("row " + rows + " is missing controls", 4, buttons.size());
			if (buttons.get(3).isEnabled())
			{
				enabledRemovals++;
			}
		}

		assertEquals(com.pkoka5.ironmanbankarchitect.organize.BankTags.all().stream()
			.filter(tag -> !com.pkoka5.ironmanbankarchitect.organize.BankTags.isOptional(tag.getKey())).count(), rows);
		// Every tag but the fallback can be taken off its tab.
		assertEquals(rows - 1, enabledRemovals);
		panel.shutdown();
	}

	/**
	 * An edited layout is no longer the layout it was loaded from, so the list
	 * must say so rather than leave a saved profile looking selected.
	 */
	@Test
	public void editingALayoutShowsItsCustomNameInTheTopChooser()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		assertEquals("Ironman", panel.presetChooser.getSelectedItem());

		panel.moveTagTo("runes", 6);

		assertEquals("Ironman: Custom layout", panel.presetChooser.getSelectedItem());
		panel.shutdown();
	}

	@Test
	public void savedLayoutsAreOfferedAndTheBundledOneComesFirst()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		panel.moveTagTo("runes", 6);
		model.saveProfile("Maugor setup", panel.layoutPlan);
		panel.tabOrderButton.doClick();
		panel.tabOrderButton.doClick();

		assertEquals("Ironman", panel.presetChooser.getItemAt(0));
		assertEquals("Ironman: Maugor setup", panel.presetChooser.getSelectedItem());
		panel.shutdown();
	}

	@Test
	public void visibleTabLayoutRefreshesWhenTheStoredPlanChangesWithoutANewPreview() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			RecordingLayoutModel model = new RecordingLayoutModel();
			IronmanBankArchitectPanel panel = panelWith(model);
			try
			{
				panel.tabOrderButton.doClick();
				BankLayoutPlan incoming = model.plan().withTagAt("runes", 9).withTagAt("food", 8);
				model.save(incoming);
				try
				{
					java.lang.reflect.Method refresh = IronmanBankArchitectPanel.class.getDeclaredMethod("refreshAnalysis");
					refresh.setAccessible(true);
					refresh.invoke(panel);
				}
				catch (ReflectiveOperationException ex)
				{
					throw new AssertionError(ex);
				}
				assertEquals(incoming.getDestinations(), panel.layoutPlan.getDestinations());
			}
			finally { panel.shutdown(); }
		});
	}

	@Test
	public void editingImmediatelyAfterExternalPlanChangePreservesTheIncomingPlacements() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			RecordingLayoutModel model = new RecordingLayoutModel();
			IronmanBankArchitectPanel panel = panelWith(model);
			try
			{
				panel.tabOrderButton.doClick();
				BankLayoutPlan incoming = model.plan().withTagAt("runes", 9);
				model.save(incoming);
				panel.moveTagTo("food", 8);
				assertEquals(incoming.withTagAt("food", 8).getDestinations(), model.plan().getDestinations());
			}
			finally { panel.shutdown(); }
		});
	}

	@Test
	public void shiftingImmediatelyAfterExternalPlanChangePreservesTheIncomingPlacements() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			RecordingLayoutModel model = new RecordingLayoutModel();
			IronmanBankArchitectPanel panel = panelWith(model);
			try
			{
				panel.tabOrderButton.doClick();
				BankLayoutPlan incoming = model.plan().withTagAt("runes", 9)
					.withTagAt("food", 8).withTagAt("cosmetics", 8);
				model.save(incoming);
				panel.shiftWithinSelected("cosmetics", -1);
				assertEquals(incoming.withTagShifted("cosmetics", -1).getDestinations(), model.plan().getDestinations());
			}
			finally { panel.shutdown(); }
		});
	}

	@Test
	public void settingsRefreshUpdatesProfilesAndOptionsEvenWhenPlanAndPreviewDoNotChange() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			ProfileLayoutModel model = new ProfileLayoutModel();
			BankLayoutPlan unchangedPlan = model.plan().withTagAt("runes", 9);
			model.saveProfile("Profile A", unchangedPlan);
			IronmanBankArchitectPanel panel = panelWith(model);
			try
			{
				panel.tabOrderButton.doClick();
				assertEquals("Ironman: Profile A", panel.presetChooser.getSelectedItem());
				assertTrue(panel.alchPileBox.isSelected());
				assertFalse(panel.showBankButton.isEnabled());
				model.profiles = BankLayoutProfiles.parse("", "").withProfile("Profile B", unchangedPlan.serialize());
				model.working = unchangedPlan;
				model.layoutOptions = new BankLayoutOptions(false, false, false);

				panel.refreshSettings();

				assertEquals("Ironman: Profile B", panel.presetChooser.getSelectedItem());
				assertEquals(3, panel.presetChooser.getItemCount());
				assertEquals("Ironman: Profile B", panel.presetChooser.getItemAt(2));
				assertFalse(panel.alchPileBox.isSelected());
				assertEquals(unchangedPlan.getDestinations(), panel.layoutPlan.getDestinations());
				assertFalse(panel.showBankButton.isEnabled());
			}
			finally { panel.shutdown(); }
		});
	}

	/**
	 * The two layout options live beside the tabs they affect. They were only in
	 * the client's plugin settings at first, where nobody arranging tabs thinks
	 * to look.
	 */
	@Test
	public void layoutOptionsSitInTheEditorAndSaveWhenTicked()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		assertTrue(panel.alchPileBox.isSelected());

		panel.alchPileBox.doClick();

		assertFalse(model.options().alchPile());
		panel.shutdown();
	}

	@Test
	public void fixedAlchChoiceSurvivesOtherLayoutEditsAndGatheringToggle() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			ProfileLayoutModel model = new ProfileLayoutModel();
			IronmanBankArchitectPanel panel = panelWith(model);
			try
			{
				panel.tabOrderButton.doClick();
				assertEquals(AlchMode.FLEXIBLE, panel.alchModeChooser.getSelectedItem());
				panel.alchModeChooser.setSelectedItem(AlchMode.FIXED);
				assertEquals(AlchMode.FIXED, model.options().alchMode());
				findChooserOver(panel, GearLayout.class).setSelectedItem(GearLayout.GRID_SETS);
				assertEquals(AlchMode.FIXED, model.options().alchMode());
				findChooserOver(panel, TabOrder.class).setSelectedItem(TabOrder.SEQUENTIAL);
				assertEquals(AlchMode.FIXED, model.options().alchMode());
				panel.alchPileBox.doClick();
				assertFalse(model.options().alchPile());
				assertFalse(panel.alchModeChooser.isEnabled());
				assertEquals(AlchMode.FIXED, panel.alchModeChooser.getSelectedItem());
				panel.alchPileBox.doClick();
				assertTrue(panel.alchModeChooser.isEnabled());
				panel.refreshSettings();
				assertEquals(AlchMode.FIXED, panel.alchModeChooser.getSelectedItem());
			}
			finally { panel.shutdown(); }
		});
	}

	@Test
	public void alchChoiceFitsNarrowSidebars() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			for (int width : new int[] {204, 225})
			{
				IronmanBankArchitectPanel panel = panelWith(new ProfileLayoutModel());
				try
				{
					panel.tabOrderButton.doClick();
					panel.alchModeChooser.setSelectedItem(AlchMode.FIXED);
					panel.setSize(width, 800);
					layoutTree(panel);
					layoutTree(panel);
					JScrollPane scroll = findScrollPane(panel);
					Rectangle bounds = SwingUtilities.convertRectangle(panel.alchModeChooser.getParent(),
						panel.alchModeChooser.getBounds(), scroll.getViewport());
					assertEquals("Alch sorting", panel.alchModeChooser.getAccessibleContext().getAccessibleName());
					String geometry = "width=" + width + ", chooser=" + bounds + ", viewport=" + scroll.getViewport().getWidth()
						+ ", view=" + scroll.getViewport().getView().getBounds() + ", minimums="
						+ Arrays.toString(Arrays.stream(((Container) scroll.getViewport().getView()).getComponents())
							.map(child -> child.getClass().getSimpleName() + child.getMinimumSize() + child.getBounds()).toArray());
					assertTrue(geometry, bounds.width > 0 && bounds.x >= 0);
					assertTrue("width=" + width + ", chooser=" + bounds + ", viewport=" + scroll.getViewport().getWidth(),
						bounds.x + bounds.width <= scroll.getViewport().getWidth());
					assertTrue("Destination cards remain readable", panel.destinationCells.get(0).getHeight() >= 40);
					scroll.getViewport().setViewPosition(new java.awt.Point(0, Math.max(0, bounds.y - 120)));
					java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, 800, 2);
					java.awt.Graphics2D graphics = image.createGraphics();
					panel.paint(graphics);
					graphics.dispose();
					try
					{
						Files.createDirectories(Paths.get("build/reports/ui"));
						javax.imageio.ImageIO.write(image, "png", Paths.get("build/reports/ui/fixed-alch-" + width + ".png").toFile());
					}
					catch (java.io.IOException ex) { throw new RuntimeException(ex); }
				}
				finally { panel.shutdown(); }
			}
		});
	}

	/**
	 * The gear tab's layout choice is asked in the tab list, not only in the
	 * client's settings: a player deciding how the gear tab should look is
	 * already looking at the tabs.
	 */
	@Test
	public void theGearTabCarriesItsLayoutChoiceBesideIt()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		IronmanBankArchitectPanel panel = panelWith(model);
		panel.tabOrderButton.doClick();

		JComboBox<?> chooser = findChooserOver(panel, GearLayout.class);
		assertNotNull("the gear tab should carry a layout choice", chooser);
		assertEquals(GearLayout.GRID_STYLES, chooser.getSelectedItem());

		chooser.setSelectedItem(GearLayout.GRID_SETS);

		assertEquals(GearLayout.GRID_SETS, model.options().gearLayout());
		panel.shutdown();
	}

	/**
	 * The closed box says which question it answers. Showing the bare value put
	 * it under the tag chooser looking like a second copy of it, and the
	 * maintainer scanned straight past his own feature.
	 */
	@Test
	@SuppressWarnings("unchecked")
	public void theLayoutChooserNamesItselfWhileClosed()
	{
		IronmanBankArchitectPanel panel = panelWith(new ProfileLayoutModel());
		panel.tabOrderButton.doClick();
		JComboBox<?> chooser = findChooserOver(panel, GearLayout.class);
		ListCellRenderer<Object> renderer =
			(ListCellRenderer<Object>) chooser.getRenderer();

		// Read each one before asking for the next: a list renderer hands back
		// the same label every time, so holding both would compare one cell
		// with itself.
		String closed = ((JLabel) renderer.getListCellRendererComponent(
			new JList<>(), GearLayout.GRID_STYLES, -1, false, false)).getText();
		String open = ((JLabel) renderer.getListCellRendererComponent(
			new JList<>(), GearLayout.GRID_STYLES, 0, false, false)).getText();

		assertEquals("Layout: Best in slot", closed);
		assertEquals("Best in slot", open);
		panel.shutdown();
	}

	/** The first combo box offering the given kind of value, anywhere in the panel. */
	private static JComboBox<?> findChooserOver(Container container, Class<?> valueType)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JComboBox)
			{
				JComboBox<?> chooser = (JComboBox<?>) child;
				if (chooser.getItemCount() > 0 && valueType.isInstance(chooser.getItemAt(0)))
				{
					return chooser;
				}
			}
			if (child instanceof Container)
			{
				JComboBox<?> found = findChooserOver((Container) child, valueType);
				if (found != null)
				{
					return found;
				}
			}
		}
		return null;
	}

	@Test
	public void reopeningTheEditorShowsTheStoredOptions()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		model.saveOptions(new BankLayoutOptions(false, false, false));
		IronmanBankArchitectPanel panel = panelWith(model);

		panel.tabOrderButton.doClick();

		assertFalse(panel.alchPileBox.isSelected());
		panel.shutdown();
	}

	@Test
	public void changingOneLayoutOptionPreservesOtherOptionsAndShowsTheCustomInTheTopChooser()
	{
		ProfileLayoutModel model = new ProfileLayoutModel();
		model.saveOptions(new BankLayoutOptions(true, false, false, java.util.Collections.emptyMap(),
			GearLayout.LIST, com.pkoka5.ironmanbankarchitect.organize.PotionDoseOrder.BY_FAMILY,
			com.pkoka5.ironmanbankarchitect.organize.RuneOrder.ELEMENTAL,
			com.pkoka5.ironmanbankarchitect.organize.TeleportOrder.ALPHABETICAL, false));
		IronmanBankArchitectPanel panel = panelWith(model);
		try
		{
			panel.tabOrderButton.doClick();
			panel.alchPileBox.doClick();
			assertEquals(GearLayout.LIST, model.options().gearLayout());
			assertFalse(model.options().fillHerbloreRows());
			assertFalse(model.options().gatherFrequentlyUsed());
			assertTrue(model.options().alchPile());
			assertEquals("Ironman: Custom layout", panel.presetChooser.getSelectedItem());
			JComboBox<?> gear = findChooserOver(panel.layoutRows, GearLayout.class);
			gear.setSelectedItem(GearLayout.GRID_SETS);
			assertFalse(model.options().gatherFrequentlyUsed());
			assertFalse(model.options().fillHerbloreRows());
		}
		finally { panel.shutdown(); }
	}

	/** A model that keeps its profiles in memory, standing in for the config. */
	private static final class ProfileLayoutModel extends TestBankLayoutModel
	{
		private BankLayoutPlan working = BankLayoutPlan.defaultFor(BankPresets.IRONMAN);
		private BankLayoutProfiles profiles = BankLayoutProfiles.parse("", "");
		private BankLayoutOptions layoutOptions = BankLayoutOptions.DEFAULTS;

		@Override
		public BankLayoutOptions options()
		{
			return layoutOptions;
		}

		@Override
		public void saveOptions(BankLayoutOptions options)
		{
			save(working);
			layoutOptions = options;
		}

		@Override
		public com.pkoka5.ironmanbankarchitect.organize.BankPreset preset()
		{
			return BankPresets.IRONMAN;
		}

		@Override
		public BankLayoutPlan plan()
		{
			return working;
		}

		@Override
		public void save(BankLayoutPlan plan)
		{
			profiles = profiles.withProfile(profiles.isDefaultActive() ? profiles.freeName("Custom layout")
				: profiles.getActiveName(), plan.serialize());
			working = plan;
		}

		@Override
		public List<String> profileNames()
		{
			return profiles.names();
		}

		@Override
		public String matchingProfile()
		{
			return profiles.getActiveName();
		}

		@Override
		public void selectProfile(String name)
		{
			profiles = profiles.withActive(name);
			working = BankLayoutPlan.parse(BankPresets.IRONMAN, profiles.activePlan());
		}

		@Override
		public void saveProfile(String name, BankLayoutPlan plan, BlueprintItemOrders orders)
		{
			profiles = profiles.withProfile(name, plan.serialize());
			working = plan;
		}

		@Override
		public void deleteProfile(String name)
		{
			profiles = profiles.without(name);
		}
	}

	private static void collectButtons(Container container, List<AbstractButton> found)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof AbstractButton)
			{
				found.add((AbstractButton) child);
			}
			else if (child instanceof Container)
			{
				collectButtons((Container) child, found);
			}
		}
	}

	private static String destinationText(IronmanBankArchitectPanel panel, int destination)
	{
		String expected = destination == 0 ? "Main section" : "Tab " + destination;
		StringBuilder text = new StringBuilder();
		boolean collecting = false;
		for (Component child : panel.layoutRows.getComponents())
		{
			String heading = headerText(child);
			if (heading != null)
			{
				if (collecting) break;
				collecting = heading.equals(expected) || heading.startsWith(expected + " -");
				if (collecting) text.append(heading).append('\n');
			}
			else if (collecting && child instanceof JLabel)
			{
				text.append(((JLabel) child).getText()).append('\n');
			}
			else if (collecting && child instanceof Container)
			{
				assertTrue("Destination content must be visible", child.isVisible());
				collectLabelText((Container) child).forEach(label -> text.append(label).append('\n'));
			}
		}
		assertTrue("Missing visible heading for " + expected, text.length() > 0);
		return text.toString();
	}

	private static String headerText(Component child)
	{
		List<String> labels = child instanceof JLabel
			? java.util.Collections.singletonList(((JLabel) child).getText())
			: child instanceof Container ? collectLabelText((Container) child) : java.util.Collections.emptyList();
		for (String text : labels)
			if (text.startsWith("Main section") || text.matches("Tab [1-9]( -.*)?")) return text;
		return null;
	}

	private static int countRows(JPanel rows)
	{
		int count = 0;
		for (Component child : rows.getComponents())
		{
			if (child instanceof JPanel && headerText(child) == null)
			{
				count++;
			}
		}

		return count;
	}

	private static JScrollPane findScrollPane(Container container)
	{
		for (Component component : container.getComponents())
		{
			if (component instanceof JScrollPane)
			{
				return (JScrollPane) component;
			}
			if (component instanceof Container)
			{
				JScrollPane nested = findScrollPane((Container) component);
				if (nested != null)
				{
					return nested;
				}
			}
		}
		return null;
	}
}

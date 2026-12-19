package headless.changemode;

import net.atlanticbb.tantlinger.ui.text.actions.StepnumberLinkPanel;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.DiagramToolBar;
import specman.clipboard.SpecmanClipboardContent;
import specman.clipboard.SpecmanStepsTransferable;
import specman.editarea.TextEditArea;
import specman.editarea.markups.MarkupType;
import specman.model.v002.Markup_V002;
import specman.ops.buttons.CreateIfElseStepOpButton;
import specman.ops.buttons.CreateWhileStepOpButton;
import specman.view.AbstractSchrittView;
import specman.view.EinfacherSchrittView;
import specman.view.IfElseSchrittView;
import specman.view.WhileSchrittView;
import specman.visitor.StepCollector;
import specman.visitor.TextAreaCollector;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static common.UiInputConventions.menuShortcutMask;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.editarea.markups.MarkupSearchPurpose.All;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.COPY_ITEM;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.PASTE_ITEM;

/**
 * Verifies that pasting steps while change tracking is enabled marks both the step panels and the
 * texts inside the pasted steps with the active change set.
 */
class StepPasteInChangeModeTest extends AbstractChangemodeTest {

  private static final ChangeSet YELLOW = ChangeSet.ALL.get("yellow");
  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testInternalPasteOfUntrackedStepMarksPanelAndTextInCurrentChangeSet() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    enableChangeMode(YELLOW);

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step2);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    EinfacherSchrittView pastedYellow = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertColoredBy(pastedYellow, YELLOW);

    specman.selectChangeSet(TARGET);
    specman.clickContextMenuItem(pastedYellow, PASTE_ITEM);
    EinfacherSchrittView pastedBlue = specman.findStepByStepID("4", EinfacherSchrittView.class);
    assertColoredBy(pastedBlue, TARGET);

    specman.undo();
    specman.assertStepNumbers("1", "2", "3");

    specman.redo();
    specman.assertStepNumbers("1", "2", "3", "4");
    assertColoredBy(specman.findStepByStepID("4", EinfacherSchrittView.class), TARGET);
  }

  @Test
  void testInternalPasteOfStepFromEarlierChangeSetReassignsTextAndPanelToCurrentChangeSet() {
    enableChangeMode(EARLIER);
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    assertColoredBy(step1, EARLIER);
    specman.selectChangeSet(TARGET);

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step1);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    EinfacherSchrittView pasted = specman.findStepByStepID("2", EinfacherSchrittView.class);
    assertColoredBy(pasted, TARGET);
  }

  @Test
  void testInternalPasteWithStepnumberLinkMarksTextAndLinkAsChanged() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    TextEditArea text = step2.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("See  now");
    text.setCaretPosition(5); // between "See " and " now"
    specman.focus(step2);
    StepnumberLinkPanel panel = specman.doEditStepnumberLink();
    specman.choose(panel, step1);
    String expectedPlainText = text.getPlainText();

    enableChangeMode(TARGET);
    specman.clickContextMenuItem(step2, COPY_ITEM);
    specman.focus(step2);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    TextEditArea pastedText = pasted.getFirstEditArea().asTextArea();
    assertEquals(expectedPlainText, pastedText.getPlainText());
    List<Markup_V002> markups = pastedText.findMarkups(All);
    assertTrue(markups.stream().anyMatch(m -> m.type == MarkupType.Changed && TARGET.name.equals(m.changeset)),
        "expected Changed markup in " + TARGET + ": " + markups);
    assertTrue(markups.stream().anyMatch(m -> m.type == MarkupType.ChangedSteplink && TARGET.name.equals(m.changeset)),
        "expected ChangedSteplink markup in " + TARGET + ": " + markups);
    assertWholeTextCoveredBy(markups, expectedPlainText.length(), TARGET);
  }

  @Test
  void testInternalPasteRemovesDeletedTextRunsAndMarksRemainingText() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    TextEditArea text = step1.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step1, text, 5, 8);
    addAtEnd(step1, text, "X");
    assertEquals("abc defX", text.getPlainText());
    specman.selectChangeSet(TARGET);

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step1);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    EinfacherSchrittView pasted = specman.findStepByStepID("2", EinfacherSchrittView.class);
    TextEditArea pastedText = pasted.getFirstEditArea().asTextArea();
    assertEquals("abc X", pastedText.getPlainText());
    for (int i = 0; i < pastedText.getPlainText().length(); i++) {
      assertFalse(isStruckThrough(pastedText, i), "character " + i + " must not be struck through");
    }
    pastedText.cleanupText();
    assertWholeTextMarkedAsChangedBy(pastedText, TARGET);
  }

  @Test
  void testInternalPasteOfStructuredStepMarksOwnTextsAndBranchHeadingsButKeepsSubsteps() {
    specman.click(CreateIfElseStepOpButton.class);
    IfElseSchrittView original = specman.findStepByStepID("1", IfElseSchrittView.class);
    enableChangeMode(TARGET);

    specman.clickContextMenuItem(original, COPY_ITEM);
    specman.focus(original);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    IfElseSchrittView pasted = specman.findStepByStepID("3", IfElseSchrittView.class);
    assertTrue(pasted.getChangeInfo().isAdded(), "pasted step must be added");
    assertEquals(TARGET, pasted.getChangeInfo().changeSet());
    assertOwnTextsAddedAndSubstepsUntouched(pasted);
  }

  @Test
  void testExternalPasteInChangeModeMarksStepAndSubstepsCompletely() throws Exception {
    specman.click(CreateWhileStepOpButton.class);
    WhileSchrittView original = specman.findStepByStepID("1", WhileSchrittView.class);
    specman.clickContextMenuItem(original, COPY_ITEM);
    SpecmanClipboardContent copied = (SpecmanClipboardContent)
        specman.clipboard().getData(SpecmanStepsTransferable.SPECMAN_STEPS_FLAVOR);
    specman.clipboard().setContents(
        new SpecmanStepsTransferable(new SpecmanClipboardContent("other-instance", copied.serializedSteps)),
        null);

    enableChangeMode(TARGET);
    specman.focus(original);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    WhileSchrittView pasted = specman.findStepByStepID("2", WhileSchrittView.class);
    assertColoredBy(pasted, TARGET);
  }

  @Test
  void testAcceptAndRejectChangesOnPastedStep() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    enableChangeMode(TARGET);

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step1);
    specman.press(KeyEvent.VK_V, menuShortcutMask());
    EinfacherSchrittView pasted = specman.findStepByStepID("2", EinfacherSchrittView.class);
    assertColoredBy(pasted, TARGET);

    specman.click(DiagramToolBar.ACCEPT_CHANGES_BUTTON);
    assertUncolored(pasted);

    specman.press(KeyEvent.VK_V, menuShortcutMask());
    specman.assertStepNumbers("1", "2", "3");
    specman.click(DiagramToolBar.REJECT_CHANGES_BUTTON);
    specman.assertStepNumbers("1", "2");
  }

  private static void assertWholeTextCoveredBy(List<Markup_V002> markups, int length, ChangeSet changeSet) {
    List<Markup_V002> sorted = markups.stream()
        .sorted((a, b) -> Integer.compare(a.from, b.from))
        .toList();
    int next = 0;
    for (Markup_V002 m : sorted) {
      assertEquals(changeSet.name, m.changeset, "markup changeset: " + m);
      assertTrue(m.type.marksChange(), "markup must mark change: " + m);
      assertEquals(next, m.from, "gap or overlap in markups: " + sorted);
      next = m.to + 1;
    }
    assertEquals(length, next, "markups must cover the full text: " + sorted);
  }

  private static void assertOwnTextsAddedAndSubstepsUntouched(AbstractSchrittView step) {
    Set<TextEditArea> substepTexts = substepsOf(step).stream()
        .flatMap(substep -> textsOf(substep).stream())
        .collect(Collectors.toSet());
    for (TextEditArea text : textsOf(step)) {
      if (substepTexts.contains(text)) {
        assertNoChangeMarkups(text);
        assertTrue(text.getChangeInfo().isUntracked(), "text in a substep must stay untracked");
      }
      else {
        assertWholeTextMarkedAsChangedBy(text, TARGET);
      }
    }
    for (AbstractSchrittView substep : substepsOf(step)) {
      assertTrue(substep.getChangeInfo().isUntracked(), "substep " + substep.getNumber() + " must stay untracked");
    }
  }

  private static List<AbstractSchrittView> substepsOf(AbstractSchrittView step) {
    StepCollector collector = new StepCollector();
    step.traverse(collector);
    return collector.steps().stream().filter(collected -> collected != step).toList();
  }

  private static List<TextEditArea> textsOf(AbstractSchrittView step) {
    TextAreaCollector collector = new TextAreaCollector();
    step.traverse(collector);
    return collector.textAreas();
  }
}

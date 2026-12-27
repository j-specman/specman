package headless.steps;

import headless.HeadlessExtension;
import headless.SpecmanFT;
import net.atlanticbb.tantlinger.ui.text.actions.PasteAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import specman.ChangeInfo;
import specman.clipboard.SpecmanClipboardContent;
import specman.clipboard.SpecmanStepsTransferable;
import specman.editarea.TextEditArea;
import specman.model.v002.AbstractStepModel_V002;
import specman.model.v002.EditorContentModel_V002;
import specman.model.v002.SimpleStepModel_V002;
import specman.model.v002.StepSequenceModel_V002;
import specman.model.v002.WhileStepModel_V002;
import specman.model.v002.io.ModelSerializer_V002;
import specman.ops.buttons.AbstractCreateStepOpButton;
import specman.ops.buttons.CreateBreakStepOpButton;
import specman.ops.buttons.CreateCaseStepOpButton;
import specman.ops.buttons.CreateIfElseStepOpButton;
import specman.ops.buttons.CreateIfStepOpButton;
import specman.ops.buttons.CreateSimpleStepOpButton;
import specman.ops.buttons.CreateSubsequenceStepOpButton;
import specman.ops.buttons.CreateWhileStepOpButton;
import specman.ops.buttons.CreateWhileWhileStepOpButton;
import specman.view.AbstractSchrittView;
import specman.view.BreakSchrittView;
import specman.view.CaseSchrittView;
import specman.view.EinfacherSchrittView;
import specman.view.IfElseSchrittView;
import specman.view.IfSchrittView;
import specman.view.RoundedBorderDecorationStyle;
import specman.view.SubsequenzSchrittView;
import specman.view.WhileSchrittView;
import specman.view.WhileWhileSchrittView;

import javax.swing.Action;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import java.awt.Component;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static common.UiInputConventions.menuShortcutMask;
import static headless.HeadlessExtension.specman;
import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static specman.i18n.Messages.i18n;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.COPY_ITEM;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.CUT_ITEM;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.DELETE_ITEM;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.PASTE_ITEM;

/** Deleting, copying and cutting steps via the step number's context menu and pasting them elsewhere. */
@ExtendWith(HeadlessExtension.class)
class StepDeleteCutCopyPasteTest {

  /**
   * Scenario: Step 1 is of the type under test, followed by a simple step 2. The user copies step 1 and pastes it
   * behind step 2. The pasted step is a complete copy of step 1 including its substeps and its text, but all
   * pasted steps have new IDs. Step 1 and step 2 stay as they are.
   */
  @ParameterizedTest
  @MethodSource("testCopyPasteBehindOtherStep_params")
  void testCopyPasteBehindOtherStep(
      Class<? extends AbstractCreateStepOpButton> buttonType, Class<? extends AbstractSchrittView> stepType,
      List<String> expectedStepNumbers) {
    specman.click(buttonType);
    AbstractSchrittView original = specman.findStepByStepID("1", stepType);
    String originalText = original.getFirstEditArea().asTextArea().getPlainText();
    specman.focus(original);
    EinfacherSchrittView simpleStep = specman.clickNewSimpleStep();
    List<AbstractSchrittView> stepsBeforePaste = List.copyOf(specman.listAllSteps());
    int originalSize = stepsBeforePaste.size() - 1; // The original step with its substeps, i.e. all but the simple step

    specman.clickContextMenuItem(original, COPY_ITEM);
    specman.clickContextMenuItem(simpleStep, PASTE_ITEM);

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(expectedStepNumbers);
    List<AbstractSchrittView> steps = specman.listAllSteps();
    assertEquals(stepsBeforePaste, steps.subList(0, stepsBeforePaste.size()), "existing steps must be untouched");
    List<AbstractSchrittView> pasted = steps.subList(stepsBeforePaste.size(), steps.size());
    assertEquals(viewTypes(stepsBeforePaste.subList(0, originalSize)), viewTypes(pasted));
    assertNotSame(original, pasted.get(0));
    assertNotEquals(original.getId(), pasted.get(0).getId());
    Set<String> existingIds = stepsBeforePaste.stream().map(AbstractSchrittView::getId).collect(toSet());
    pasted.forEach(step -> assertFalse(existingIds.contains(step.getId()), "pasted step " + step.getNumber() + " must have a new ID"));
    assertEquals(originalText, pasted.get(0).getFirstEditArea().asTextArea().getPlainText());
  }

  /**
   * Scenario: Step 1 is of the type under test, followed by a simple step 2. The user cuts step 1 and pastes it
   * behind the remaining simple step. Cutting removes the step from the model, so pasting it back within the
   * same instance keeps the IDs of the step and all its substeps. Links to these steps stay valid.
   */
  @ParameterizedTest
  @MethodSource("testCutPasteKeepsStepIds_params")
  void testCutPasteKeepsStepIds(
      Class<? extends AbstractCreateStepOpButton> buttonType, Class<? extends AbstractSchrittView> stepType) {
    specman.click(buttonType);
    AbstractSchrittView original = specman.findStepByStepID("1", stepType);
    specman.focus(original);
    EinfacherSchrittView simpleStep = specman.clickNewSimpleStep();
    List<AbstractSchrittView> stepsBeforeCut = List.copyOf(specman.listAllSteps());
    List<String> originalIds = stepIds(stepsBeforeCut.subList(0, stepsBeforeCut.size() - 1));
    String simpleStepId = simpleStep.getId();

    specman.clickContextMenuItem(original, CUT_ITEM);
    specman.clickContextMenuItem(simpleStep, PASTE_ITEM);

    assertEquals(List.of(), specman.shownMessages());
    List<AbstractSchrittView> steps = specman.listAllSteps();
    assertEquals(simpleStepId, steps.get(0).getId());
    assertEquals(originalIds, stepIds(steps.subList(1, steps.size())));
  }

  /** Scenario: Two simple steps, the user deletes step 1 via the context menu. The remaining step moves up to number 1.
   * Undo restores the deleted step in its old place, redo deletes it again. */
  @Test
  void testDeleteUndoRedo() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String deletedText = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    String stayText = step2.getFirstEditArea().asTextArea().getPlainText();
    assertNotEquals(deletedText, stayText, "the steps must be distinguishable by their texts");

    specman.clickContextMenuItem(step1, DELETE_ITEM);
    specman.assertStepNumbers(List.of("1"));
    assertStepTexts(stayText);

    specman.undo();
    specman.assertStepNumbers(List.of("1", "2"));
    assertStepTexts(deletedText, stayText);

    specman.redo();
    specman.assertStepNumbers(List.of("1"));
    assertStepTexts(stayText);
    assertEquals(List.of(), specman.shownMessages());
  }

  /** Scenario: Two simple steps, the user copies step 1 and pastes it behind step 2. Undoing removes the pasted
   * step 3 only, the copy action itself is not part of the undo history. Redo brings the pasted step back with its text. */
  @Test
  void testPasteUndoRedo() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String originalText = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.clickContextMenuItem(step2, PASTE_ITEM);
    specman.assertStepNumbers(List.of("1", "2", "3"));

    specman.undo();
    specman.assertStepNumbers(List.of("1", "2"));

    specman.redo();
    specman.assertStepNumbers(List.of("1", "2", "3"));
    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertEquals(originalText, pasted.getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: Two simple steps, the user cuts step 1 and pastes it behind the remaining step, which is step 1 now.
   * Undo removes the pasted step, a second undo restores the cut step in its old place. Redo repeats both. */
  @Test
  void testCutPasteUndoRedo() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String cutText = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    String stayText = step2.getFirstEditArea().asTextArea().getPlainText();
    assertNotEquals(cutText, stayText, "the steps must be distinguishable by their texts");

    specman.clickContextMenuItem(step1, CUT_ITEM);
    specman.assertStepNumbers(List.of("1"));
    specman.clickContextMenuItem(step2, PASTE_ITEM);
    assertStepTexts(stayText, cutText);

    specman.undo();
    assertStepTexts(stayText);

    specman.undo();
    assertStepTexts(cutText, stayText);

    specman.redo();
    assertStepTexts(stayText);

    specman.redo();
    assertStepTexts(stayText, cutText);
    assertEquals(List.of(), specman.shownMessages());
  }

  private static void assertStepTexts(String... expectedTexts) {
    List<String> texts = specman.listAllSteps().stream()
      .map(step -> step.getFirstEditArea().asTextArea().getPlainText())
      .toList();
    assertEquals(List.of(expectedTexts), texts);
  }

  /**
   * Scenario: While step 1 contains a simple step 1.1 and a break step 1.2 with the catch sequence 1.2.1.
   * A simple step 2 follows, as the last step of the diagram can't be removed. Cutting the while step takes the
   * break step and its catch sequence along, so nothing gets lost and the user is not asked.
   */
  @Test
  void testCutStepWithBreakStepAndItsCatchSequenceAsksNothing() {
    WhileSchrittView whileStep = createWhileStepWithLinkedBreakStep();
    specman.focus(whileStep);
    specman.clickNewSimpleStep();
    specman.assertStepNumbers(List.of("1", "1.1", "1.2", "1.2.1", "2"));

    specman.clickContextMenuItem(whileStep, CUT_ITEM);

    specman.assertStepNumbers(List.of("1"));
    assertEquals(List.of(), specman.shownMessages());
  }

  /**
   * Scenario: Same diagram as above, but the user cuts the break step alone. Its catch sequence stays behind in
   * the while step and would be removed, so the user is warned. Cancelling the warning cuts nothing.
   */
  @Test
  void testCutBreakStepWithCatchSequenceOutsideCanBeCancelled() {
    createWhileStepWithLinkedBreakStep();
    BreakSchrittView breakStep = specman.findStepByStepID("1.2", BreakSchrittView.class);
    specman.answerConfirmDialogsWith(JOptionPane.CANCEL_OPTION);

    specman.clickContextMenuItem(breakStep, CUT_ITEM);

    assertEquals(List.of(i18n("msg.cut.external.catches.message", 1)), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "1.1", "1.2", "1.2.1"));
  }

  /** Scenario: Same as above, but the user confirms the warning. The break step and its catch sequence are gone. */
  @Test
  void testCutBreakStepWithCatchSequenceOutsideCanBeConfirmed() {
    createWhileStepWithLinkedBreakStep();
    BreakSchrittView breakStep = specman.findStepByStepID("1.2", BreakSchrittView.class);

    specman.clickContextMenuItem(breakStep, CUT_ITEM);

    assertEquals(List.of(i18n("msg.cut.external.catches.message", 1)), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "1.1"));
  }

  /** Scenario: Two simple steps; step 1 is copied, text in step 2 is selected, and the user presses paste shortcut.
   * The copied step is pasted after step 2 with a new ID, step 2's text and selection are untouched, and undo/redo work. */
  @Test
  void testPasteCopiedStepByShortcutWithSelectionAndUndoRedo() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    TextEditArea step2TextArea = step2.getFirstEditArea().asTextArea();
    String step2Text = step2TextArea.getPlainText();

    specman.clickContextMenuItem(step1, COPY_ITEM);
    step2TextArea.select(1, Math.min(4, step2TextArea.getDocument().getLength()));
    specman.focus(step2);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(step2Text, step2TextArea.getPlainText());
    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertEquals(step1Text, pasted.getFirstEditArea().asTextArea().getPlainText());
    assertNotEquals(step1.getId(), pasted.getId());
    assertNotEquals(step2.getId(), pasted.getId());

    specman.undo();
    specman.assertStepNumbers(List.of("1", "2"));

    specman.redo();
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(step1Text, specman.findStepByStepID("3", EinfacherSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: Step 1 is cut and pasted by shortcut while focused inside the remaining step.
   * The cut step is pasted after it keeping its original ID and text, and the target step's text is unchanged. */
  @Test
  void testPasteCutStepByShortcut() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Id = step1.getId();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    String step2Text = step2.getFirstEditArea().asTextArea().getPlainText();

    specman.clickContextMenuItem(step1, CUT_ITEM);
    specman.focus(step2);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2"));
    assertEquals(step2Text, step2.getFirstEditArea().asTextArea().getPlainText());
    EinfacherSchrittView pasted = specman.findStepByStepID("2", EinfacherSchrittView.class);
    assertEquals(step1Id, pasted.getId());
    assertEquals(step1Text, pasted.getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: Step 1 is copied and pasted via the Edit menu Paste action while focused inside step 2.
   * The copied step is pasted after step 2 and step 2's text is unchanged. */
  @Test
  void testPasteCopiedStepViaEditMenu() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    String step2Text = step2.getFirstEditArea().asTextArea().getPlainText();

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step2);
    triggerEditMenuAction(PasteAction.class);

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(step2Text, step2.getFirstEditArea().asTextArea().getPlainText());
    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertEquals(step1Text, pasted.getFirstEditArea().asTextArea().getPlainText());
    assertNotEquals(step1.getId(), pasted.getId());
  }

  /** Scenario: Step 1 is copied and paste is pressed while focused in the Intro area.
   * The copied step is appended to the main sequence with a new ID, Intro text stays unchanged, and undo/redo work. */
  @Test
  void testPasteCopiedStepInIntroAppendsToMainSequence() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    specman.clickNewSimpleStep();
    TextEditArea introText = specman.getIntro().getFirstEditArea().asTextArea();
    String introTextBefore = introText.getPlainText();

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(introText);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(introTextBefore, introText.getPlainText());
    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertEquals(step1Text, pasted.getFirstEditArea().asTextArea().getPlainText());
    assertNotEquals(step1.getId(), pasted.getId());

    specman.undo();
    specman.assertStepNumbers(List.of("1", "2"));

    specman.redo();
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(step1Text, specman.findStepByStepID("3", EinfacherSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: Step 1 is copied and pasted via the Edit menu while focused in the Outro area.
   * The copied step is appended to the main sequence with a new ID and Outro text stays unchanged. */
  @Test
  void testPasteCopiedStepInOutroAppendsToMainSequence() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    specman.clickNewSimpleStep();
    TextEditArea outroText = specman.getOutro().getFirstEditArea().asTextArea();
    String outroTextBefore = outroText.getPlainText();

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(outroText);
    triggerEditMenuAction(PasteAction.class);

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2", "3"));
    assertEquals(outroTextBefore, outroText.getPlainText());
    EinfacherSchrittView pasted = specman.findStepByStepID("3", EinfacherSchrittView.class);
    assertEquals(step1Text, pasted.getFirstEditArea().asTextArea().getPlainText());
    assertNotEquals(step1.getId(), pasted.getId());
  }

  /** Scenario: On a fresh empty diagram with the welcome message, a copied step is on the clipboard and the user
   * pastes while focused in Intro. The welcome message is dropped, the step is added as step 1, and Intro is unchanged. */
  @Test
  void testPasteCopiedStepInIntroOnEmptyDiagramDropsWelcomeMessage() {
    assertNull(specman.getHauptSequenzContainer());
    TextEditArea introText = specman.getIntro().getFirstEditArea().asTextArea();
    String introTextBefore = introText.getPlainText();
    putStepOnClipboard(simpleStepModel("Pasted simple step"));

    specman.focus(introText);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals(List.of(), specman.shownMessages());
    assertNotNull(specman.getHauptSequenzContainer());
    specman.assertStepNumbers(List.of("1"));
    assertEquals("Pasted simple step", specman.findStepByStepID("1", EinfacherSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
    assertEquals(introTextBefore, introText.getPlainText());
  }

  /** Scenario: On a fresh empty diagram where no text area has ever been focused, a copied structured step is on the
   * clipboard and the user triggers Paste via the Edit menu. The welcome message is dropped and the step and its
   * substep are numbered 1 and 1.1. */
  @Test
  void testPasteCopiedStepWithoutFocusOnEmptyDiagramViaEditMenu() {
    assertNull(specman.getHauptSequenzContainer());
    assertNull(specman.getLastFocusedTextArea());
    StepSequenceModel_V002 loopSequence = new StepSequenceModel_V002(
      AbstractStepModel_V002.generateId(), ChangeInfo.UNTRACKED, null);
    loopSequence.steps.add(simpleStepModel("Loop body"));
    WhileStepModel_V002 whileStep = new WhileStepModel_V002(
      AbstractStepModel_V002.generateId(), "1",
      new EditorContentModel_V002("Loop condition", ChangeInfo.UNTRACKED),
      null, ChangeInfo.UNTRACKED, false, loopSequence, 18, null, RoundedBorderDecorationStyle.None, List.of());
    putStepOnClipboard(whileStep);

    triggerEditMenuAction(PasteAction.class);

    assertEquals(List.of(), specman.shownMessages());
    assertNotNull(specman.getHauptSequenzContainer());
    specman.assertStepNumbers(List.of("1", "1.1"));
    assertEquals("Loop condition", specman.findStepByStepID("1", WhileSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
    assertEquals("Loop body", specman.findStepByStepID("1.1", EinfacherSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: Step 1 is copied, a new empty diagram is created, and the user triggers Paste via the Edit menu.
   * The welcome message is dropped and the copied step is added as step 1 without touching the orphaned editor. */
  @Test
  void testPasteCopiedStepAfterNewDiagramViaEditMenu() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    String step1Text = step1.getFirstEditArea().asTextArea().getPlainText();
    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.getUndoManager().discardAllEdits();
    SpecmanFT.onEdt(specman::diagrammNeu);
    assertNull(specman.getHauptSequenzContainer());

    triggerEditMenuAction(PasteAction.class);

    assertEquals(List.of(), specman.shownMessages());
    assertNotNull(specman.getHauptSequenzContainer());
    specman.assertStepNumbers(List.of("1"));
    assertEquals(step1Text, specman.findStepByStepID("1", EinfacherSchrittView.class)
      .getFirstEditArea().asTextArea().getPlainText());
  }

  /** Scenario: On a fresh empty diagram with only plain text on the clipboard, triggering Paste via the Edit menu
   * does nothing and leaves the welcome message in place. */
  @Test
  void testPastePlainTextWithoutFocusOnEmptyDiagramDoesNothing() {
    assertNull(specman.getHauptSequenzContainer());
    specman.clipboard().setContents(new StringSelection("plain text"), null);

    triggerEditMenuAction(PasteAction.class);

    assertEquals(List.of(), specman.shownMessages());
    assertNull(specman.getHauptSequenzContainer());
    assertEquals(List.of(), specman.listAllSteps());
  }

  private static SimpleStepModel_V002 simpleStepModel(String text) {
    return new SimpleStepModel_V002(
      AbstractStepModel_V002.generateId(), "1",
      new EditorContentModel_V002(text, ChangeInfo.UNTRACKED),
      null, ChangeInfo.UNTRACKED, null, RoundedBorderDecorationStyle.None, List.of());
  }

  private static void putStepOnClipboard(AbstractStepModel_V002 model) {
    String serialized = new ModelSerializer_V002().serializeStep(model);
    SpecmanClipboardContent content = new SpecmanClipboardContent(specman.instanceId(), serialized);
    specman.clipboard().setContents(new SpecmanStepsTransferable(content), null);
  }

  /** Scenario: In change mode, step 2 is marked as deleted so clipboard operations are disallowed on it.
   * Pressing paste while focused in step 2 neither pastes a step nor inserts raw serialized step code. */
  @Test
  void testPasteCopiedStepInDeletedStepDoesNothing() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    specman.toggleChangeMode();
    specman.clickContextMenuItem(step2, DELETE_ITEM);
    assertFalse(step2.allowsClipboardOperations(), "deleted step must disallow clipboard operations");
    String step2TextBefore = step2.getFirstEditArea().asTextArea().getPlainText();

    specman.clickContextMenuItem(step1, COPY_ITEM);
    specman.focus(step2);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals(List.of(), specman.shownMessages());
    specman.assertStepNumbers(List.of("1", "2"));
    assertEquals(step2TextBefore, step2.getFirstEditArea().asTextArea().getPlainText());
  }

  private static void triggerEditMenuAction(Class<? extends Action> actionType) {
    JMenuBar menuBar = specman.getJMenuBar();
    for (int i = 0; i < menuBar.getMenuCount(); i++) {
      JMenu menu = menuBar.getMenu(i);
      if (menu == null) {
        continue;
      }
      for (Component c : menu.getMenuComponents()) {
        if (c instanceof JMenuItem item && actionType.isInstance(item.getAction())) {
          item.doClick(0);
          return;
        }
      }
    }
    throw new AssertionError("No menu item found for action " + actionType.getSimpleName());
  }

  /** Creates the diagram 1 (while) containing 1.1 (simple) and 1.2 (break) with the catch sequence 1.2.1 in the while step. */
  private static WhileSchrittView createWhileStepWithLinkedBreakStep() {
    specman.click(CreateWhileStepOpButton.class);
    WhileSchrittView whileStep = specman.findStepByStepID("1", WhileSchrittView.class);
    specman.focus(specman.findSubstep(whileStep, "1.1", EinfacherSchrittView.class));
    specman.click(CreateBreakStepOpButton.class);
    BreakSchrittView breakStep = specman.findStepByStepID("1.2", BreakSchrittView.class);
    specman.focus(specman.findSubstep(whileStep, "1.1", EinfacherSchrittView.class));
    specman.choose(specman.clickCreateCatchButton(), breakStep);
    return whileStep;
  }

  static Stream<Arguments> testCopyPasteBehindOtherStep_params() {
    return Stream.of(
      Arguments.of(CreateSimpleStepOpButton.class, EinfacherSchrittView.class, List.of("1", "2", "3")),
      Arguments.of(CreateWhileStepOpButton.class, WhileSchrittView.class, List.of("1", "1.1", "2", "3", "3.1")),
      Arguments.of(CreateWhileWhileStepOpButton.class, WhileWhileSchrittView.class, List.of("1", "1.1", "2", "3", "3.1")),
      Arguments.of(CreateIfElseStepOpButton.class, IfElseSchrittView.class, List.of("1", "1.1", "2.1", "3", "4", "4.1", "5.1")),
      Arguments.of(CreateIfStepOpButton.class, IfSchrittView.class, List.of("1", "1.1", "2", "3", "3.1")),
      Arguments.of(CreateCaseStepOpButton.class, CaseSchrittView.class,
        List.of("1", "1.1", "2.1", "3.1", "4", "5", "5.1", "6.1", "7.1")),
      Arguments.of(CreateSubsequenceStepOpButton.class, SubsequenzSchrittView.class, List.of("1", "1.1", "2", "3", "3.1")),
      Arguments.of(CreateBreakStepOpButton.class, BreakSchrittView.class, List.of("1", "2", "3")));
  }

  static Stream<Arguments> testCutPasteKeepsStepIds_params() {
    return testCopyPasteBehindOtherStep_params().map(args -> Arguments.of(args.get()[0], args.get()[1]));
  }

  private static List<String> stepIds(List<AbstractSchrittView> steps) {
    return steps.stream().map(AbstractSchrittView::getId).toList();
  }

  private static List<Class<?>> viewTypes(List<AbstractSchrittView> steps) {
    return steps.stream().<Class<?>>map(Object::getClass).toList();
  }
}

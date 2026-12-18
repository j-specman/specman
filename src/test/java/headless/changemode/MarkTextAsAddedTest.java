package headless.changemode;

import net.atlanticbb.tantlinger.ui.text.actions.StepnumberLinkPanel;
import org.junit.jupiter.api.Test;
import specman.Aenderungsart;
import specman.ChangeSet;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.editarea.markups.MarkupType;
import specman.model.v002.Markup_V002;
import specman.undo.manager.UndoRecording;
import specman.view.EinfacherSchrittView;

import java.awt.event.KeyEvent;
import java.util.List;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.editarea.document.WrappedDocumentUtil.elementHatDurchgestrichenenText;
import static specman.editarea.markups.MarkupSearchPurpose.All;

/**
 * A text can be made an addition of a change set after the fact, whatever has been changed in it before: It is
 * marked as changed completely by the target change set, text marked as deleted is gone, as an added text knows no
 * deletions.
 */
class MarkTextAsAddedTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testOriginalTextBecomesAddedAsAWhole() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("abc def");
    enableChangeMode(TARGET);

    markAsAdded(text);

    assertEquals("abc def", text.getPlainText());
    assertWholeTextMarkedAsChangedBy(text, TARGET);
    assertEquals(Aenderungsart.Hinzugefuegt, text.getChangeInfo().art());
    assertEquals(TARGET, text.getChangeInfo().changeSet());
    assertEquals(TARGET.panelColor(), text.getBackground());
  }

  @Test
  void testDeletedTextIsRemovedAndEarlierChangesAreTakenOver() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step, text, 5, 8);
    addAtEnd(step, text, "X");
    assertEquals("abc defX", text.getPlainText());
    specman.selectChangeSet(TARGET);

    markAsAdded(text);

    assertEquals("abc X", text.getPlainText());
    text.cleanupText(); // Saving does it too: Merges the text sections which differ only in a formatting detail
    assertWholeTextMarkedAsChangedBy(text, TARGET);
  }

  @Test
  void testUndoRestoresDeletionAndEarlierChanges() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step, text, 5, 8);
    addAtEnd(step, text, "X");
    specman.selectChangeSet(TARGET);
    markAsAdded(text);

    specman.undo();

    assertEquals("abc defX", text.getPlainText());
    assertTrue(isStruckThrough(text, 4), "'d' struck through again");
    assertTrue(!isStruckThrough(text, 0), "'a' not struck through");
    List<Markup_V002> markups = text.findMarkups(All);
    assertTrue(markups.stream().allMatch(markup -> markup.changeset.equals(EARLIER.name)), "markups of the earlier change set: " + markups);
    assertTrue(text.getChangeInfo().isUntracked(), "text is untracked again");
  }

  @Test
  void testStepnumberLinkKeepsItsOwnChangedStyle() {
    EinfacherSchrittView step1 = specman.clickNewSimpleStep();
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    TextEditArea text = step2.getFirstEditArea().asTextArea();
    text.setText("");
    specman.focus(step2);
    StepnumberLinkPanel panel = specman.doEditStepnumberLink();
    specman.choose(panel, step1);
    enableChangeMode(TARGET);

    markAsAdded(text);

    List<Markup_V002> markups = text.findMarkups(All);
    assertEquals(1, markups.size(), "markups: " + markups);
    assertEquals(MarkupType.ChangedSteplink, markups.get(0).type);
    assertEquals(TARGET.name, markups.get(0).changeset);
  }

  @Test
  void testEmptyTextHasNoMarkup() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.setText("");
    enableChangeMode(TARGET);

    markAsAdded(text);

    assertNoChangeMarkups(text);
    assertEquals(Aenderungsart.Hinzugefuegt, text.getChangeInfo().art());
  }

  private static void markAsAdded(TextEditArea text) {
    try (UndoRecording ur = specman.composeUndo()) {
      text.markAsAddedUDBL(TARGET);
    }
  }

  /** Selects the characters between the two document offsets and presses Delete, which marks them as deleted. */
  private static void deleteSelected(EinfacherSchrittView step, TextEditArea text, int from, int to) {
    text.select(from, to);
    specman.press(step, KeyEvent.VK_DELETE);
  }

  private static void addAtEnd(EinfacherSchrittView step, TextEditArea text, String added) {
    text.setCaretPosition(text.getDocument().getLength());
    specman.press(step, KeyEvent.VK_A);
    text.replaceSelection(added);
  }

  private static boolean isStruckThrough(TextEditArea text, int index) {
    WrappedDocument document = text.getWrappedDocument();
    WrappedPosition position = document.start().inc(index);
    WrappedElement character = document.getCharacterElement(position);
    return elementHatDurchgestrichenenText(character);
  }
}

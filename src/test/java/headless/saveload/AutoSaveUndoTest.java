package headless.saveload;

import headless.changemode.AbstractChangemodeTest;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.clipboard.SpecmanTextTransferable;
import specman.editarea.TextEditArea;
import specman.model.v002.Markup_V002;
import specman.model.v002.TextEditAreaModel_V002;
import specman.undo.manager.UndoRecording;
import specman.view.EinfacherSchrittView;

import javax.swing.JComponent;
import javax.swing.text.DefaultCaret;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import static common.input.UiInputConventions.menuShortcutMask;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.COPY_ITEM;

/**
 * Generating a formatted model from a {@link TextEditArea} (e.g. during background auto-save or step copy)
 * must not replace the live Swing document content behind the undo manager's back, otherwise undoing
 * earlier text edits fails against stale {@code BranchElement}s.
 */
class AutoSaveUndoTest extends AbstractChangemodeTest {

  private static final ChangeSet YELLOW = ChangeSet.ALL.get("yellow");

  @Test
  void testUndoAndRedoOfFormattedPasteAfterPausedModelGeneration() {
    copyFormattedWord("<b>vocabulary</b>", "vocabulary");
    enableChangeMode(YELLOW);
    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea text = target.getFirstEditArea().asTextArea();
    text.selectAll();
    typeCharacters(target, text, "Test");
    assertEquals("Test", text.getPlainText());

    pasteAt(target, text, 3); // between "Te" and "st" (leading newline is at 0)
    assertEquals("Tevocabularyst", text.getPlainText());

    try (UndoRecording ur = specman.pauseUndo()) {
      target.generiereModel(true);
    }

    specman.undo();
    assertEquals("Test", text.getPlainText());

    specman.redo();
    assertEquals("Tevocabularyst", text.getPlainText());
  }

  @Test
  void testUndoAndRedoOfFormattedPasteAfterCopyingStep() {
    copyFormattedWord("<b>vocabulary</b>", "vocabulary");
    enableChangeMode(YELLOW);
    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea text = target.getFirstEditArea().asTextArea();
    text.selectAll();
    typeCharacters(target, text, "Test");

    pasteAt(target, text, 3);
    assertEquals("Tevocabularyst", text.getPlainText());

    specman.clickContextMenuItem(target, COPY_ITEM);

    specman.undo();
    assertEquals("Test", text.getPlainText());

    specman.redo();
    assertEquals("Tevocabularyst", text.getPlainText());
  }

  @Test
  void testFormattedModelCleansUpAndMergesMarkupsWithoutMutatingLiveText() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("abc def");
    enableChangeMode(ChangeSet.ALL.get("pink"));
    deleteSelected(step, text, 5, 8);
    addAtEnd(step, text, "X");
    specman.selectChangeSet(YELLOW);
    try (UndoRecording ur = specman.composeUndo()) {
      text.markAsAddedUDBL(YELLOW);
    }

    TextEditAreaModel_V002 model = text.toModel(true);

    assertEquals("abc X", model.plainText);
    assertEquals(1, model.markups.size(), "adjacent markups merged in serialized model: " + model.markups);
    Markup_V002 markup = model.markups.get(0);
    assertEquals(0, markup.from);
    assertEquals(4, markup.to);
    assertEquals(YELLOW.name, markup.changeset);

    specman.undo();
    assertEquals("abc defX", text.getPlainText());
  }

  private static void copyFormattedWord(String html, String plain) {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText(html);
    sourceText.selectAll();
    TextEditAreaModel_V002 model = sourceText.copySection(
      sourceText.getWrappedSelectionStart(), sourceText.getWrappedSelectionEnd().dec()).getTextWithMarkups(true);
    specman.clipboard().setContents(new SpecmanTextTransferable(model, new StringSelection(plain)), null);
  }

  private static void pasteAt(EinfacherSchrittView step, TextEditArea text, int caretOffset) {
    specman.layoutComponents();
    text.setCaretPosition(caretOffset);
    ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    specman.focus(step);
    specman.press(KeyEvent.VK_V, menuShortcutMask());
  }

  private static void typeCharacters(EinfacherSchrittView step, TextEditArea text, String characters) {
    ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    for (char character : characters.toCharArray()) {
      specman.press(step, KeyEvent.VK_A);
      KeyEvent typed = new KeyEvent((JComponent) text, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0,
        KeyEvent.VK_UNDEFINED, character);
      for (KeyListener listener : text.getKeyListeners()) {
        listener.keyTyped(typed);
      }
      if (!typed.isConsumed()) {
        text.replaceSelection(String.valueOf(character));
      }
    }
  }
}

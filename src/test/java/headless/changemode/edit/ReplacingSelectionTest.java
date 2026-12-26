package headless.changemode.edit;

import headless.changemode.AbstractChangemodeTest;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.clipboard.SpecmanTextTransferable;
import specman.model.v002.TextEditAreaModel_V002;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.view.EinfacherSchrittView;

import javax.swing.JComponent;
import javax.swing.text.DefaultCaret;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import static common.input.UiInputConventions.menuShortcutMask;
import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static specman.editarea.document.WrappedDocumentUtil.elementHatDurchgestrichenenText;

/**
 * Replacing a selected text by typing or pasting in change mode: Added text is replaced for real, original text is
 * marked as deleted, and everything inserted, including the first typed character, is marked as changed by the
 * chosen change set.
 */
class ReplacingSelectionTest extends AbstractChangemodeTest {

  private static final ChangeSet CHANGE_SET = ChangeSet.ALL.get("blue");

  @Test
  void testTypingOverInitialTextOfNewStep() {
    enableChangeMode(CHANGE_SET);
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();

    typeCharacters(step, text, "ab");

    assertEquals("ab", text.getPlainText());
    assertWholeTextMarkedAsChangedBy(text, CHANGE_SET);
  }

  @Test
  void testTypingOverOriginalTextMarksItAsDeletedAndKeepsItBeforeTheNewText() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("hello");
    enableChangeMode(CHANGE_SET);
    text.selectAll();

    typeCharacters(step, text, "ab");

    assertEquals("helloab", text.getPlainText());
    assertStruckThrough(text, 0, 5, true);
    assertStruckThrough(text, 5, 7, false);
  }

  @Test
  void testPastingOverInitialTextOfNewStep() {
    enableChangeMode(CHANGE_SET);
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    copyText(source, "copied");
    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea text = target.getFirstEditArea().asTextArea();
    text.selectAll();

    paste(target, text);

    assertEquals("copied", text.getPlainText());
    assertWholeTextMarkedAsChangedBy(text, CHANGE_SET);
  }

  @Test
  void testPastingOverOriginalTextMarksItAsDeletedAndKeepsItBeforeTheNewText() {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    copyText(source, "copied");
    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea text = target.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection("hello");
    enableChangeMode(CHANGE_SET);
    text.selectAll();

    paste(target, text);

    assertEquals("hellocopied", text.getPlainText());
    assertStruckThrough(text, 0, 5, true);
    assertStruckThrough(text, 5, 11, false);
  }

  private static void assertStruckThrough(TextEditArea text, int from, int to, boolean expected) {
    WrappedDocument document = text.getWrappedDocument();
    WrappedPosition position = document.start().inc(from);
    for (int index = from; index < to; index++) {
      WrappedElement character = document.getCharacterElement(position);
      assertEquals(expected, elementHatDurchgestrichenenText(character),
        "character " + index + " of '" + text.getPlainText() + "' struck through");
      position = position.inc();
    }
  }

  /** Puts the text on the test clipboard like the copy handler does on the system clipboard, which is not available here. */
  private static void copyText(EinfacherSchrittView step, String content) {
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection(content);
    text.selectAll();
    TextEditAreaModel_V002 model = text.copySection(
      text.getWrappedSelectionStart(), text.getWrappedSelectionEnd().dec()).getTextWithMarkups(true);
    specman.clipboard().setContents(new SpecmanTextTransferable(model, new StringSelection(content)), null);
  }

  private static void paste(EinfacherSchrittView step, TextEditArea text) {
    ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    specman.focus(step);
    specman.press(KeyEvent.VK_V, menuShortcutMask());
  }

  /** Swing's order for each character: The key listeners see the press and the typed event, then the text component
   * inserts the character. The caret follows document changes, as it does on the event dispatch thread. */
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

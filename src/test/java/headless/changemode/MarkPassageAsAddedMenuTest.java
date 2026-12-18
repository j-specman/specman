package headless.changemode;

import headless.SpecmanFT;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.view.EinfacherSchrittView;

import javax.swing.JMenuItem;
import java.awt.Component;
import java.util.List;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.editarea.TextPassageContextMenu.MARK_ADDED_ITEM;
import static specman.editarea.markups.MarkupSearchPurpose.All;
import static specman.i18n.Messages.i18n;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.DELETE_ITEM;

/**
 * The context menu of a selected text passage offers marking the passage as added in change mode, unless the text is
 * deleted or the current change set has added the whole passage already. All passages in these tests start at the
 * beginning of the text, as the simulated right click hits the first character.
 */
class MarkPassageAsAddedMenuTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testNotAvailableOutsideChangeMode() {
    TextEditArea text = textOf(specman.clickNewSimpleStep(), "abc def");

    assertFalse(markAddedItem(text, 3).isEnabled());
  }

  @Test
  void testMarksSelectedPassageAsAdded() {
    TextEditArea text = textOf(specman.clickNewSimpleStep(), "abc def");
    enableChangeMode(TARGET);
    JMenuItem item = markAddedItem(text, 3);
    assertTrue(item.isEnabled());

    item.doClick(0);

    assertEquals(List.of("0..2"), markupRanges(text));
    specman.undo();
    assertEquals(List.of(), markupRanges(text));
  }

  @Test
  void testNotAvailableForPassageAddedByTheCurrentChangeSet() {
    TextEditArea text = textOf(specman.clickNewSimpleStep(), "abc def");
    enableChangeMode(TARGET);
    markAddedItem(text, 3).doClick(0);

    assertFalse(markAddedItem(text, 3).isEnabled(), "passage added already");
    assertTrue(markAddedItem(text, 5).isEnabled(), "passage reaching beyond what is added");
  }

  @Test
  void testAvailableForPassageAddedByAnotherChangeSet() {
    TextEditArea text = textOf(specman.clickNewSimpleStep(), "abc def");
    enableChangeMode(EARLIER);
    markAddedItem(text, 3).doClick(0);
    specman.selectChangeSet(TARGET);

    assertTrue(markAddedItem(text, 3).isEnabled());
  }

  @Test
  void testAvailableForPassageWithDeletion() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step, "abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step, text, 1, 4);

    assertTrue(markAddedItem(text, 3).isEnabled(), "marking removes the deletion");
  }

  @Test
  void testNotAvailableForDeletedText() {
    specman.clickNewSimpleStep();
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step, "abc def");
    enableChangeMode(TARGET);
    specman.clickContextMenuItem(step, DELETE_ITEM);
    assertTrue(step.getChangeInfo().isDeleted(), "step must be marked as deleted");

    assertFalse(markAddedItem(text, 3).isEnabled());
  }

  private static TextEditArea textOf(EinfacherSchrittView step, String content) {
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection(content);
    return text;
  }

  /** Selects the beginning of the text up to, but not including, the character with the given offset, right-clicks
   * the selection and returns the menu item as initialized for it. */
  private static JMenuItem markAddedItem(TextEditArea text, int selectedLength) {
    specman.layoutComponents();
    WrappedDocument document = text.getWrappedDocument();
    text.select(document.fromModel(0).unwrap(), document.fromModel(selectedLength).unwrap());
    SpecmanFT.rightClick(text);
    String itemText = i18n(MARK_ADDED_ITEM);
    for (Component component : specman.textPassagePopupMenu().getComponents()) {
      if (component instanceof JMenuItem item && itemText.equals(item.getText())) {
        return item;
      }
    }
    throw new IllegalStateException("No context menu item '" + itemText + "'");
  }

  private static List<String> markupRanges(TextEditArea text) {
    return text.findMarkups(All).stream().map(markup -> markup.from + ".." + markup.to).toList();
  }
}

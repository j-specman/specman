package headless.text;

import headless.HeadlessExtension;
import headless.SpecmanFT;
import net.atlanticbb.tantlinger.ui.text.actions.HTMLInlineAction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import specman.editarea.TextEditArea;
import specman.view.EinfacherSchrittView;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import java.awt.Component;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Right-clicking a text opens a context menu, which works on the text selection. */
@ExtendWith(HeadlessExtension.class)
class TextPassageContextMenuOpenerTest {

  @Test
  void testBoldFromContextMenuAppliesToSelection() {
    TextEditArea text = textWithSelection("abc def", 1, 4);

    SpecmanFT.rightClick(text);
    boldItem().doClick(0);

    assertTrue(text.getText().contains("<b>abc</b>"), "html: " + text.getText());
    assertEquals("abc def", text.getPlainText());
  }

  @Test
  void testTextSizeFromSubmenuAppliesToSelection() {
    TextEditArea text = textWithSelection("abc def", 1, 4);
    String htmlBefore = text.getText();

    SpecmanFT.rightClick(text);
    largestSizeItem().doClick(0);

    assertNotEquals(htmlBefore, text.getText());
    assertEquals("abc def", text.getPlainText());
  }

  @Test
  void testRightClickOutsideSelectionMovesCaret() {
    TextEditArea text = textWithSelection("abc def", 5, 8);

    SpecmanFT.rightClick(text);

    assertEquals(1, text.getCaretPosition());
    assertEquals(text.getSelectionStart(), text.getSelectionEnd(), "selection is gone");
  }

  /** Document offsets start at 1: the text is preceded by a protected newline. */
  private static TextEditArea textWithSelection(String content, int from, int to) {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.setText(content);
    specman.focus(step);
    specman.layoutComponents();
    text.select(from, to);
    return text;
  }

  private static JMenuItem largestSizeItem() {
    for (Component component : specman.textPassagePopupMenu().getComponents()) {
      if (component instanceof JMenu sizeMenu) {
        return (JMenuItem) sizeMenu.getMenuComponent(sizeMenu.getMenuComponentCount() - 1);
      }
    }
    throw new IllegalStateException("No size submenu in the text context menu");
  }

  private static JMenuItem boldItem() {
    for (Component component : specman.textPassagePopupMenu().getComponents()) {
      if (component instanceof JMenuItem item
        && item.getAction() instanceof HTMLInlineAction action
        && action.getTag() == javax.swing.text.html.HTML.Tag.B) {
        return item;
      }
    }
    throw new IllegalStateException("No bold item in the text context menu");
  }
}

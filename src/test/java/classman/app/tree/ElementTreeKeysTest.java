package classman.app.tree;

import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The key F2 doesn't rename in the tree of the model: users don't look for it, a double click and the menu do it. */
class ElementTreeKeysTest {
  private static final KeyStroke F2 = KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0);

  @Test
  void f2DoesNothingInEditableTree() {
    ElementTree tree = new ElementTree(true);

    Object action = tree.getInputMap(JComponent.WHEN_FOCUSED).get(F2);

    assertEquals("none", action);
    assertEquals(null, tree.getActionMap().get(action));
  }

  @Test
  void otherKeysStayAsTheyAre() {
    ElementTree tree = new ElementTree(true);

    assertNotEquals(null, tree.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0)));
  }
}

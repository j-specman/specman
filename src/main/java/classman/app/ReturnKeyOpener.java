package classman.app;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

/** Does with the selected element of a tree what {@link DoubleClickOpener} does with the one which is double-clicked, when
 * the user presses Return: opens a diagram, or shows the properties of a stereotype. Return on another kind of element
 * does what the tree did with it before, if it did something. */
final class ReturnKeyOpener {
  private static final KeyStroke RETURN = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0);
  private static final String ACTION_NAME = "openSelected";

  private ReturnKeyOpener() {
  }

  /** @param type the kind of element which Return is for */
  static <T> void install(JTree tree, Class<T> type, Consumer<T> opening) {
    InputMap inputMap = tree.getInputMap(JComponent.WHEN_FOCUSED);
    ActionMap actionMap = tree.getActionMap();
    Object previousName = inputMap.get(RETURN);
    Action previous = previousName == null ? null : actionMap.get(previousName);
    inputMap.put(RETURN, ACTION_NAME);
    actionMap.put(ACTION_NAME, new AbstractAction() {
      @Override
      public void actionPerformed(ActionEvent event) {
        Object selected = selectedElement(tree);
        if (type.isInstance(selected)) {
          opening.accept(type.cast(selected));
        }
        else if (previous != null) {
          previous.actionPerformed(event);
        }
      }
    });
  }

  private static Object selectedElement(JTree tree) {
    TreePath path = tree.getSelectionPath();
    return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }
}

package classman.app;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Does something with an element of a tree when the user double-clicks it: opens a diagram, or shows the properties of a
 * stereotype. A double click on another kind of element does nothing here. */
class DoubleClickOpener<T> extends MouseAdapter {
  private static final int OPENING_CLICKS = 2;

  private final JTree tree;
  private final Class<T> type;
  private final Consumer<T> opening;

  /** @param type the kind of element which the double click is for */
  DoubleClickOpener(JTree tree, Class<T> type, Consumer<T> opening) {
    this.tree = tree;
    this.type = type;
    this.opening = opening;
  }

  @Override
  public void mouseClicked(MouseEvent event) {
    if (event.getClickCount() != OPENING_CLICKS || event.getButton() != MouseEvent.BUTTON1) {
      return;
    }
    TreePath path = tree.getPathForLocation(event.getX(), event.getY());
    if (path != null && type.isInstance(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject())) {
      opening.accept(type.cast(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject()));
    }
  }
}

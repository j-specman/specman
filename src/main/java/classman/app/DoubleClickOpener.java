package classman.app;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Does something with an element of a tree when the user double-clicks it: opens a diagram, or shows the properties of a
 * stereotype. A double click on another kind of element does nothing here, and neither does one where the tree says it
 * doesn't count. */
class DoubleClickOpener<T> extends MouseAdapter {
  private static final int OPENING_CLICKS = 2;

  private final JTree tree;
  private final Class<T> type;
  private final Consumer<T> opening;
  private final Predicate<Point> isWhereItOpens;

  /** @param type the kind of element which the double click is for */
  DoubleClickOpener(JTree tree, Class<T> type, Consumer<T> opening) {
    this(tree, type, opening, point -> true);
  }

  /** @param isWhereItOpens tells for the point of the double click, in the coordinates of the tree, whether it opens */
  DoubleClickOpener(JTree tree, Class<T> type, Consumer<T> opening, Predicate<Point> isWhereItOpens) {
    this.tree = tree;
    this.type = type;
    this.opening = opening;
    this.isWhereItOpens = isWhereItOpens;
  }

  @Override
  public void mouseClicked(MouseEvent event) {
    if (event.getClickCount() != OPENING_CLICKS || event.getButton() != MouseEvent.BUTTON1
        || !isWhereItOpens.test(event.getPoint())) {
      return;
    }
    TreePath path = tree.getPathForLocation(event.getX(), event.getY());
    if (path != null && type.isInstance(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject())) {
      opening.accept(type.cast(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject()));
    }
  }
}

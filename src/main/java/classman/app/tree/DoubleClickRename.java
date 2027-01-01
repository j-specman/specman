package classman.app.tree;

import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Diagram_LIMO;

import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** A double click on a package or class lets the user type its name, as in the diagram editor. So does a double click on
 * the name of a diagram, while one on its icon opens it. */
class DoubleClickRename extends MouseAdapter {
  private final ElementTree tree;

  DoubleClickRename(ElementTree tree) {
    this.tree = tree;
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 2) {
      return;
    }
    TreePath path = tree.getPathForLocation(e.getX(), e.getY());
    if (path != null && isRenamedByDoubleClick(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject(),
      tree.isOnIconAt(e.getPoint()))) {
      tree.startEditingAtPath(path);
    }
  }

  private static boolean isRenamedByDoubleClick(Object element, boolean isOnIcon) {
    return element instanceof AbstractNode_LIMO && !(isOnIcon && element instanceof Diagram_LIMO);
  }
}

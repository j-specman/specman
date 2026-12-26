package classman.app.tree;

import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Diagram_LIMO;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** A double click on a package or class lets the user type its name, as in the diagram editor. A diagram is not renamed
 * that way, a double click opens it. */
class DoubleClickRename extends MouseAdapter {
  private final JTree tree;

  DoubleClickRename(JTree tree) {
    this.tree = tree;
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 2) {
      return;
    }
    TreePath path = tree.getPathForLocation(e.getX(), e.getY());
    if (path != null && isRenamedByDoubleClick(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject())) {
      tree.startEditingAtPath(path);
    }
  }

  private static boolean isRenamedByDoubleClick(Object element) {
    return element instanceof AbstractNode_LIMO && !(element instanceof Diagram_LIMO);
  }
}

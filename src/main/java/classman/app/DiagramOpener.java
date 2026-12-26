package classman.app;

import classman.model.live.Diagram_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Opens a diagram when the user double-clicks it in a tree. */
class DiagramOpener extends MouseAdapter {
  private static final int OPENING_CLICKS = 2;

  private final JTree tree;
  private final Consumer<Diagram_LIMO> opening;

  DiagramOpener(JTree tree, Consumer<Diagram_LIMO> opening) {
    this.tree = tree;
    this.opening = opening;
  }

  @Override
  public void mouseClicked(MouseEvent event) {
    if (event.getClickCount() != OPENING_CLICKS || event.getButton() != MouseEvent.BUTTON1) {
      return;
    }
    TreePath path = tree.getPathForLocation(event.getX(), event.getY());
    if (path != null && ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject() instanceof Diagram_LIMO diagram) {
      opening.accept(diagram);
    }
  }
}

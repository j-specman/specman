package classman.app;

import classman.app.tree.PendingNode;
import classman.app.tree.PendingRowHost;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeCellEditor;
import javax.swing.tree.TreePath;

/** Lets the user type the name of a new element into its place in a tree: only a name makes the element, in one step for
 * undo. With no name, or if the user gives up, there is no element and nothing to undo. */
final class NewElementTyping {
  private NewElementTyping() {
  }

  /** Puts the place of the element into the tree, selects it and starts the typing there. */
  static void start(JTree tree, PendingRowHost host, PendingNode pending) {
    DefaultMutableTreeNode place = host.addPending(pending);
    TreePath path = new TreePath(place.getPath());
    tree.expandPath(path.getParentPath());
    tree.setSelectionPath(path);
    SwingUtilities.invokeLater(() -> startTyping(tree, host, place, path));
  }

  /** Shows the place and starts the editing in it. That waits until the tree has made room for the new row, otherwise the
   * place can be out of sight, which leaves the user with a field which can't be seen. */
  private static void startTyping(JTree tree, PendingRowHost host, DefaultMutableTreeNode place, TreePath path) {
    if (place.getParent() == null) {
      return;
    }
    tree.scrollPathToVisible(path);
    TreeCellEditor editor = tree.getCellEditor();
    editor.addCellEditorListener(new PendingCreationEnd(editor, host));
    tree.startEditingAtPath(path);
  }
}

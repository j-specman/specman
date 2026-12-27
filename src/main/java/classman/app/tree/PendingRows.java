package classman.app.tree;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;

/** The one place for a new element which a tree model can have, for the models of the trees which have one. */
final class PendingRows {
  private final DefaultTreeModel model;
  private DefaultMutableTreeNode row;

  PendingRows(DefaultTreeModel model) {
    this.model = model;
  }

  /** Puts the place below the node as its last child; a place which is there already is taken out first.
   * @return the tree node of the place */
  DefaultMutableTreeNode add(DefaultMutableTreeNode parentNode, PendingNode pending) {
    remove();
    row = new DefaultMutableTreeNode(pending);
    model.insertNodeInto(row, parentNode, parentNode.getChildCount());
    return row;
  }

  void remove() {
    DefaultMutableTreeNode removed = row;
    row = null;
    if (removed != null && removed.getParent() != null) {
      model.removeNodeFromParent(removed);
    }
  }

  /** The user has typed the name of the place: the place is gone either way, and a name makes the element.
   * @return true if the value belongs to the place, which then needs nothing more */
  boolean handleNamed(Object userObject, String newName) {
    if (!(userObject instanceof PendingNode pending)) {
      return false;
    }
    remove();
    if (!newName.isEmpty()) {
      pending.named(newName);
    }
    return true;
  }
}

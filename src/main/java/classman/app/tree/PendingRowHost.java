package classman.app.tree;

import javax.swing.tree.DefaultMutableTreeNode;

/** A tree model which can hold the place of one new element, where the user types its name. */
public interface PendingRowHost {
  /** Puts the place at the end of the children of its parent, in place of another one which is there.
   * @return the tree node of the place */
  DefaultMutableTreeNode addPending(PendingNode pending);

  /** Takes the place out of the tree, if there is one. */
  void removePending();
}

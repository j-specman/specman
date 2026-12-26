package classman.app.tree;

import javax.swing.JTree;

/** A tree of elements of the live model, whose nodes are shown, and edited if the tree is editable, by their names. */
public class ElementTree extends JTree {
  /** @param editable true if the user can rename the nodes in place, which is what F2 starts */
  public ElementTree(boolean editable) {
    setCellRenderer(new ElementTreeCellRenderer());
    setShowsRootHandles(true);
    setEditable(editable);
  }

  @Override
  public String convertValueToText(Object value, boolean selected, boolean expanded, boolean leaf, int row,
                                   boolean hasFocus) {
    return ElementTreeCellRenderer.textOf(value);
  }
}

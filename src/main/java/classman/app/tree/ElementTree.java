package classman.app.tree;

import classman.diagram.common.editor.AbstractEditorPalette;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Relation_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

/** A tree of elements of the live model, whose nodes are shown, and edited if the tree is editable, by their names. The
 * members of a class and its relations can't be edited in the tree yet. */
public class ElementTree extends JTree {
  /** @param editable true if the user can rename the nodes in place, which is what F2 starts */
  public ElementTree(boolean editable) {
    setCellRenderer(new ElementTreeCellRenderer());
    setShowsRootHandles(true);
    setEditable(editable);
    setFont(getFont().deriveFont(getFont().getSize2D() * AbstractEditorPalette.TEXT_SCALE));
    setRowHeight(0);
  }

  @Override
  public boolean isPathEditable(TreePath path) {
    Object element = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return super.isPathEditable(path) && !(element instanceof AbstractMember_LIMO || element instanceof Relation_LIMO);
  }

  @Override
  public String convertValueToText(Object value, boolean selected, boolean expanded, boolean leaf, int row,
                                   boolean hasFocus) {
    return ElementTreeCellRenderer.textOf(value);
  }
}

package classman.app.tree;

import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Component;

/** Shows the elements of the live model in a tree with their names. */
public class ElementTreeCellRenderer extends DefaultTreeCellRenderer {
  @Override
  public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                boolean leaf, int row, boolean hasFocus) {
    return super.getTreeCellRendererComponent(tree, textOf(value), selected, expanded, leaf, row, hasFocus);
  }

  /** @return the text for a tree node or the element it carries */
  public static String textOf(Object value) {
    Object userObject = value instanceof DefaultMutableTreeNode treeNode ? treeNode.getUserObject() : value;
    if (userObject instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (userObject instanceof Stereotype_LIMO stereotype) {
      return stereotype.name.get();
    }
    return String.valueOf(userObject);
  }
}

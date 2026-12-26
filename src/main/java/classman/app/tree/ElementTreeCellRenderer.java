package classman.app.tree;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Component;

/** Shows the elements of the live model in a tree with their names. A class has the look of a leaf though it has members
 * below it, and a member or relation has no icon, only its text. */
public class ElementTreeCellRenderer extends DefaultTreeCellRenderer {
  @Override
  public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                boolean leaf, int row, boolean hasFocus) {
    Component component = super.getTreeCellRendererComponent(tree, textOf(value), selected, expanded, leaf, row, hasFocus);
    Object userObject = userObjectOf(value);
    if (userObject instanceof Classifier_LIMO) {
      setIcon(getLeafIcon());
    }
    else if (userObject instanceof AbstractMember_LIMO || userObject instanceof Relation_LIMO) {
      setIcon(null);
    }
    return component;
  }

  /** @return the text for a tree node or the element it carries */
  public static String textOf(Object value) {
    Object userObject = userObjectOf(value);
    if (userObject instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (userObject instanceof Stereotype_LIMO stereotype) {
      return stereotype.name.get();
    }
    if (userObject instanceof AbstractMember_LIMO member) {
      return MemberText.of(member);
    }
    if (userObject instanceof Relation_LIMO relation) {
      return RelationText.of(relation);
    }
    return String.valueOf(userObject);
  }

  private static Object userObjectOf(Object value) {
    return value instanceof DefaultMutableTreeNode treeNode ? treeNode.getUserObject() : value;
  }
}

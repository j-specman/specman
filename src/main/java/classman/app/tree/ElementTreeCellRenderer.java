package classman.app.tree;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Component;

/** Shows the elements of the live model in a tree with their names. A package has a folder, a class has the look of a
 * leaf though it has members below it, and a member or relation has no icon, only its text. */
public class ElementTreeCellRenderer extends DefaultTreeCellRenderer {
  @Override
  public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                boolean leaf, int row, boolean hasFocus) {
    Object userObject = userObjectOf(value);
    Component component = super.getTreeCellRendererComponent(tree, textShownFor(value), selected, expanded, leaf, row,
      hasFocus);
    if (userObject instanceof Package_LIMO) {
      setIcon(TreeIcons.PACKAGE);
    }
    else if (userObject instanceof Classifier_LIMO classifier) {
      setIcon(switch (classifier.kind()) {
        case CLASS -> TreeIcons.CLASS;
        case INTERFACE -> TreeIcons.INTERFACE;
        case ENUM -> TreeIcons.ENUM;
      });
    }
    else if (userObject instanceof Diagram_LIMO diagram) {
      setIcon(TreeIcons.diagramOfKind(diagram.kind()));
    }
    else if (userObject instanceof Stereotype_LIMO) {
      setIcon(TreeIcons.STEREOTYPE);
    }
    else if (userObject instanceof AbstractMember_LIMO || userObject instanceof Relation_LIMO) {
      setIcon(null);
    }
    return component;
  }

  /** @return the text which a row shows. The place for the name of a new element has no text, which would make its row
   * hardly a pixel high, and with it the field to type the name into: it shows a space, so that it is as high as a
   * name. */
  private static String textShownFor(Object value) {
    return userObjectOf(value) instanceof PendingNode ? " " : textOf(value);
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
    if (userObject instanceof PendingNode) {
      return "";
    }
    return String.valueOf(userObject);
  }

  private static Object userObjectOf(Object value) {
    return value instanceof DefaultMutableTreeNode treeNode ? treeNode.getUserObject() : value;
  }
}

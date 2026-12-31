package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Relation_LIMO;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.List;

/** The order of the children below the node of a class: first its attributes, then its methods, then the relations which
 * start at it, each kind in the order of the model. */
final class ClassChildOrder {
  private static final int ATTRIBUTES = 0;
  private static final int METHODS = 1;
  private static final int RELATIONS = 2;
  private static final int OTHERS = 3;

  private final Classifier_LIMO classifier;
  private final List<Relation_LIMO> relations;

  /** @param relations all relations of the model in their order */
  ClassChildOrder(Classifier_LIMO classifier, List<Relation_LIMO> relations) {
    this.classifier = classifier;
    this.relations = relations;
  }

  /** @return the index among the children of the node where the element goes: before the first child which belongs behind
   * it, else last */
  int placeOf(DefaultMutableTreeNode classNode, AbstractElement_LIMO element) {
    for (int index = 0; index < classNode.getChildCount(); index++) {
      Object sibling = ((DefaultMutableTreeNode) classNode.getChildAt(index)).getUserObject();
      if (isBehind(sibling, element)) {
        return index;
      }
    }
    return classNode.getChildCount();
  }

  /** @return whether the tree node is the first of a block below a class and has another block before it, so that a line
   * between the blocks is drawn above it */
  static boolean startsBlock(Object treeNode) {
    if (!(treeNode instanceof DefaultMutableTreeNode node) || node.getPreviousSibling() == null) {
      return false;
    }
    int block = blockOf(node.getUserObject());
    int blockBefore = blockOf(node.getPreviousSibling().getUserObject());
    return block != OTHERS && blockBefore != OTHERS && block != blockBefore;
  }

  private boolean isBehind(Object sibling, Object element) {
    int siblingBlock = blockOf(sibling);
    int elementBlock = blockOf(element);
    if (siblingBlock != elementBlock) {
      return siblingBlock > elementBlock;
    }
    return positionOf(sibling) > positionOf(element);
  }

  private static int blockOf(Object element) {
    if (element instanceof Attribute_LIMO) {
      return ATTRIBUTES;
    }
    if (element instanceof Method_LIMO) {
      return METHODS;
    }
    if (element instanceof Relation_LIMO) {
      return RELATIONS;
    }
    return OTHERS;
  }

  private int positionOf(Object element) {
    if (element instanceof AbstractMember_LIMO member) {
      return classifier.members().indexOf(member);
    }
    return relations.indexOf(element);
  }
}

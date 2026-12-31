package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Finds where nodes which are dragged over the model tree would be put. The upper and the lower edge of the row of a
 * package are the places in front of it and behind it, between them the nodes go into the package, as its last children.
 * Over the row of a class or a diagram the upper half is the place in front of it, the lower half the place behind it.
 * Over a member or a relation the place is behind the class. Behind an open package with children is the place in front
 * of its first child. A place where nothing would change, or which is not allowed, is none.
 */
final class NodeDropTargets {
  private static final double PACKAGE_EDGE = 0.25;
  private static final int LINE_HEIGHT = 2;
  private static final int OUTLINE_GROWTH = 2;

  private final JTree tree;
  private final Predicate<AbstractElement_LIMO> isLocked;

  /** @param isLocked tells whether an element can't be moved, or moved into, because a change set has removed it */
  NodeDropTargets(JTree tree, Predicate<AbstractElement_LIMO> isLocked) {
    this.tree = tree;
    this.isLocked = isLocked;
  }

  /** @param at the point in the coordinates of the tree
   * @param dragged the nodes without those which lie in another dragged node, in the order of the tree
   * @return the place for the nodes, null if there is none */
  NodeDropTarget find(Point at, List<AbstractNode_LIMO> dragged) {
    int row = tree.getClosestRowForLocation(at.x, at.y);
    if (row < 0) {
      return null;
    }
    DefaultMutableTreeNode rowNode = nodeOfRow(row);
    Object element = rowNode.getUserObject();
    boolean isBelowClass = element instanceof AbstractMember_LIMO || element instanceof Relation_LIMO;
    DefaultMutableTreeNode node = isBelowClass ? (DefaultMutableTreeNode) rowNode.getParent() : rowNode;
    if (!(node.getUserObject() instanceof AbstractNode_LIMO target)) {
      return null;
    }
    NodeDropTarget candidate = isBelowClass ? behind(node, target) : inRow(node, target, fractionOf(at, row));
    return candidate == null ? null : checked(candidate, dragged);
  }

  private NodeDropTarget inRow(DefaultMutableTreeNode node, AbstractNode_LIMO target, double fraction) {
    if (node.getParent() == null) {
      return into(node, target);
    }
    if (target instanceof Package_LIMO) {
      if (fraction < PACKAGE_EDGE) {
        return inFrontOf(node, target);
      }
      return fraction > 1 - PACKAGE_EDGE ? behind(node, target) : into(node, target);
    }
    return fraction < 0.5 ? inFrontOf(node, target) : behind(node, target);
  }

  private NodeDropTarget inFrontOf(DefaultMutableTreeNode node, AbstractNode_LIMO target) {
    Rectangle bounds = tree.getRowBounds(rowOf(node));
    return new NodeDropTarget(target.parent(), target, lineAt(bounds.x, bounds.y), false);
  }

  private NodeDropTarget behind(DefaultMutableTreeNode node, AbstractNode_LIMO target) {
    if (node.getParent() == null) {
      return null;
    }
    int row = rowOf(node);
    Rectangle bounds = tree.getRowBounds(row);
    if (target instanceof Package_LIMO packageNode && tree.isExpanded(pathOf(node)) && !packageNode.children().isEmpty()) {
      Rectangle firstChild = tree.getRowBounds(row + 1);
      return new NodeDropTarget(packageNode, packageNode.children().get(0), lineAt(firstChild.x, bounds.y + bounds.height),
        false);
    }
    Package_LIMO parent = target.parent();
    return new NodeDropTarget(parent, nextSibling(parent, target), lineAt(bounds.x, bottomOfSubtree(node, row)), false);
  }

  private NodeDropTarget into(DefaultMutableTreeNode node, AbstractNode_LIMO target) {
    if (!(target instanceof Package_LIMO packageNode)) {
      return null;
    }
    Rectangle bounds = tree.getRowBounds(rowOf(node));
    Rectangle frame = new Rectangle(bounds.x - OUTLINE_GROWTH, bounds.y, bounds.width + 2 * OUTLINE_GROWTH, bounds.height);
    return new NodeDropTarget(packageNode, null, frame, true);
  }

  private NodeDropTarget checked(NodeDropTarget candidate, List<AbstractNode_LIMO> dragged) {
    Package_LIMO parent = candidate.parent();
    if (isLocked.test(parent)) {
      return null;
    }
    for (AbstractNode_LIMO node : dragged) {
      if (isLocked.test(node) || parent.isInsideOrSame(node)) {
        return null;
      }
    }
    NodeDropTarget placed = candidate.inFrontOf(firstNotDragged(parent, candidate.before(), dragged));
    return changesOrder(placed, dragged) ? placed : null;
  }

  /** @return the child from which on the nodes are put in front, which is not itself one of the dragged nodes */
  private static AbstractNode_LIMO firstNotDragged(Package_LIMO parent, AbstractNode_LIMO before,
                                                   List<AbstractNode_LIMO> dragged) {
    AbstractNode_LIMO result = before;
    while (result != null && dragged.contains(result)) {
      result = nextSibling(parent, result);
    }
    return result;
  }

  private static boolean changesOrder(NodeDropTarget target, List<AbstractNode_LIMO> dragged) {
    List<AbstractNode_LIMO> order = new ArrayList<>(target.parent().children());
    order.removeAll(dragged);
    int index = target.before() == null ? order.size() : order.indexOf(target.before());
    order.addAll(index, dragged);
    return !order.equals(target.parent().children());
  }

  private static AbstractNode_LIMO nextSibling(Package_LIMO parent, AbstractNode_LIMO node) {
    int next = parent.children().indexOf(node) + 1;
    return next < parent.children().size() ? parent.children().get(next) : null;
  }

  /** @return the lower edge of the last visible row below the node, or of its own row if there is none */
  private int bottomOfSubtree(DefaultMutableTreeNode node, int row) {
    TreePath path = pathOf(node);
    int last = row;
    while (last + 1 < tree.getRowCount() && path.isDescendant(tree.getPathForRow(last + 1))) {
      last++;
    }
    Rectangle bounds = tree.getRowBounds(last);
    return bounds.y + bounds.height;
  }

  private Rectangle lineAt(int x, int y) {
    Rectangle visible = tree.getVisibleRect();
    return new Rectangle(x, y - LINE_HEIGHT / 2, Math.max(visible.x + visible.width - x, 1), LINE_HEIGHT);
  }

  private double fractionOf(Point at, int row) {
    Rectangle bounds = tree.getRowBounds(row);
    return Math.max(0, Math.min(1, (double) (at.y - bounds.y) / bounds.height));
  }

  private DefaultMutableTreeNode nodeOfRow(int row) {
    return (DefaultMutableTreeNode) tree.getPathForRow(row).getLastPathComponent();
  }

  private int rowOf(DefaultMutableTreeNode node) {
    return tree.getRowForPath(pathOf(node));
  }

  private static TreePath pathOf(DefaultMutableTreeNode node) {
    return new TreePath(node.getPath());
  }
}

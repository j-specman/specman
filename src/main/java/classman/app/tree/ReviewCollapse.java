package classman.app.tree;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Prepares the model tree for a review of the changes: every node with children which has no mark below it is collapsed,
 * packages and classes alike, as the user would by clicking. What has a mark below stays as it is, and a collapsed node
 * shows the marks it hides by the hint at its icon. The root stays open. Packages which are collapsed are kept in the file
 * by {@link PackageFolding}, if the tree has one. */
public final class ReviewCollapse {
  private final JTree tree;

  public ReviewCollapse(JTree tree) {
    this.tree = tree;
  }

  public void collapseUnmarked(TreeMarks marks) {
    for (DefaultMutableTreeNode node : innerNodesChildrenFirst()) {
      if (!marks.hasMarksBelow(node)) {
        tree.collapsePath(new TreePath(node.getPath()));
      }
    }
  }

  /** @return the nodes with children except the root, the deepest first. Collapsing a node inside one which is collapsed
   * opens the outer one again, so the outer ones come after the inner ones. */
  private List<DefaultMutableTreeNode> innerNodesChildrenFirst() {
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    List<DefaultMutableTreeNode> nodes = new ArrayList<>();
    for (Object each : Collections.list(root.preorderEnumeration())) {
      DefaultMutableTreeNode node = (DefaultMutableTreeNode) each;
      if (node != root && node.getChildCount() > 0) {
        nodes.add(node);
      }
    }
    Collections.reverse(nodes);
    return nodes;
  }
}

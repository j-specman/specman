package classman.app.tree;

import classman.model.live.Package_LIMO;

import javax.swing.JTree;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Keeps the packages of the model tree folded as the model says, and tells the model when the user folds or opens one,
 * so that the file keeps it. The root is the model itself and has no state of its own; classes are always shown closed. */
public final class PackageFolding implements TreeExpansionListener {
  private final JTree tree;
  private boolean isShowing;

  public PackageFolding(JTree tree) {
    this.tree = tree;
    tree.addTreeExpansionListener(this);
  }

  /** Shows all packages open except those which the model has folded, as the tree has a new model. What is inside a
   * folded package is as the model says too, for when the user opens it. The model stays as it is. */
  public void showModelState() {
    isShowing = true;
    try {
      List<TreePath> folded = new ArrayList<>();
      for (TreePath path : packagePaths()) {
        tree.expandPath(path);
        if (packageOf(path) != null && packageOf(path).isCollapsed()) {
          folded.add(path);
        }
      }
      folded.forEach(tree::collapsePath);
    }
    finally {
      isShowing = false;
    }
  }

  /** Writes how the tree shows the packages which can be seen to the model, for a model which was read anew while the
   * user had the tree the way they wanted it. */
  public void rememberView() {
    for (int row = 0; row < tree.getRowCount(); row++) {
      TreePath path = tree.getPathForRow(row);
      Package_LIMO folded = packageOf(path);
      if (folded != null) {
        folded.setCollapsed(!tree.isExpanded(path));
      }
    }
  }

  @Override
  public void treeExpanded(TreeExpansionEvent event) {
    remember(event.getPath(), false);
  }

  @Override
  public void treeCollapsed(TreeExpansionEvent event) {
    remember(event.getPath(), true);
  }

  private void remember(TreePath path, boolean isCollapsed) {
    Package_LIMO changed = packageOf(path);
    if (changed != null && !isShowing) {
      changed.setCollapsed(isCollapsed);
    }
  }

  /** @return the package of the node, null for the root and for what is no package */
  private static Package_LIMO packageOf(TreePath path) {
    boolean isRoot = path.getPathCount() == 1;
    Object userObject = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    return !isRoot && userObject instanceof Package_LIMO node ? node : null;
  }

  /** @return the paths of all nodes which are packages, the root included, parents before children */
  private List<TreePath> packagePaths() {
    List<TreePath> paths = new ArrayList<>();
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    for (Object each : Collections.list(root.preorderEnumeration())) {
      DefaultMutableTreeNode node = (DefaultMutableTreeNode) each;
      if (node.getUserObject() instanceof Package_LIMO) {
        paths.add(new TreePath(node.getPath()));
      }
    }
    return paths;
  }
}

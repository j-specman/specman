package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which nodes of a tree of elements are expanded and which are selected, by the IDs of their elements, so that the
 * same view can be given to a tree of the model which has replaced the one before. A node which is no element, like
 * the root of the profile, counts as the one which has no ID. */
public final class TreeViewState {
  private static final String NO_ELEMENT = "";

  private final Set<String> expandedIds;
  private final Set<String> selectedIds;

  private TreeViewState(Set<String> expandedIds, Set<String> selectedIds) {
    this.expandedIds = expandedIds;
    this.selectedIds = selectedIds;
  }

  /** @return what the tree shows now */
  public static TreeViewState of(JTree tree) {
    Set<String> expanded = new HashSet<>();
    Set<String> selected = new HashSet<>();
    for (TreePath path : pathsOf(tree)) {
      if (tree.isExpanded(path)) {
        expanded.add(keyOf(path));
      }
      if (tree.isPathSelected(path)) {
        selected.add(keyOf(path));
      }
    }
    return new TreeViewState(expanded, selected);
  }

  /** Expands and selects the nodes of the tree which have the elements of this state, as far as it still has them. */
  public void applyTo(JTree tree) {
    List<TreePath> toSelect = new ArrayList<>();
    for (TreePath path : pathsOf(tree)) {
      if (expandedIds.contains(keyOf(path))) {
        tree.expandPath(path);
      }
      if (selectedIds.contains(keyOf(path))) {
        toSelect.add(path);
      }
    }
    tree.setSelectionPaths(toSelect.toArray(new TreePath[0]));
  }

  private static List<TreePath> pathsOf(JTree tree) {
    List<TreePath> paths = new ArrayList<>();
    if (tree.getModel().getRoot() instanceof DefaultMutableTreeNode root) {
      for (Object each : Collections.list(root.preorderEnumeration())) {
        paths.add(new TreePath(((DefaultMutableTreeNode) each).getPath()));
      }
    }
    return paths;
  }

  private static String keyOf(TreePath path) {
    TreeNode node = (TreeNode) path.getLastPathComponent();
    Object userObject = ((DefaultMutableTreeNode) node).getUserObject();
    return userObject instanceof AbstractElement_LIMO element ? element.id() : NO_ELEMENT;
  }
}

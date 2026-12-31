package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.LiveModelSaver;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.Collections;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A tree of a model which was read again looks the way the user had it: expanded nodes and the selection stay. */
class TreeViewStateTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  /** The nodes are found by the IDs of their elements, since the elements of the new model are other objects. */
  @Test
  void expansionAndSelectionSurviveReload() throws Exception {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    Package_LIMO billing = model.createPackage(model.root(), "Billing");
    Package_LIMO core = model.createPackage(model.root(), "Core");
    model.createClassifier(billing, ClassKind_V001.CLASS, "Rechnung");
    Classifier_LIMO kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    JTree tree = treeOf(model);
    tree.expandPath(pathOf(tree, core.id()));
    tree.setSelectionPath(pathOf(tree, kunde.id()));
    TreeViewState state = TreeViewState.of(tree);

    JTree reloadedTree = treeOf(LiveModelLoader.loadText(LiveModelSaver.saveText(model)));
    state.applyTo(reloadedTree);

    assertTrue(reloadedTree.isExpanded(pathOf(reloadedTree, core.id())));
    assertFalse(reloadedTree.isExpanded(pathOf(reloadedTree, billing.id())));
    assertEquals(kunde.id(), idOf(reloadedTree.getSelectionPath()));
  }

  /** What the new model doesn't have any more is just not found. */
  @Test
  void vanishedNodesAreIgnored() throws Exception {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    Package_LIMO core = model.createPackage(model.root(), "Core");
    JTree tree = treeOf(model);
    tree.expandPath(pathOf(tree, core.id()));
    tree.setSelectionPath(pathOf(tree, core.id()));
    TreeViewState state = TreeViewState.of(tree);

    ClassmanModel_LIMO reloaded = LiveModelLoader.loadText(LiveModelSaver.saveText(model));
    reloaded.remove(reloaded.find(core.id(), Package_LIMO.class));
    JTree reloadedTree = treeOf(reloaded);
    state.applyTo(reloadedTree);

    assertTrue(reloadedTree.isSelectionEmpty());
  }

  private static JTree treeOf(ClassmanModel_LIMO model) {
    JTree tree = new ElementTree(true);
    tree.setModel(new ModelTreeModel(model));
    return tree;
  }

  private static TreePath pathOf(JTree tree, String id) {
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    for (Object each : Collections.list(root.preorderEnumeration())) {
      DefaultMutableTreeNode node = (DefaultMutableTreeNode) each;
      if (idOfNode(node).equals(id)) {
        return new TreePath(node.getPath());
      }
    }
    throw new IllegalArgumentException(id);
  }

  private static String idOf(TreePath path) {
    return idOfNode((DefaultMutableTreeNode) path.getLastPathComponent());
  }

  private static String idOfNode(DefaultMutableTreeNode node) {
    return ((AbstractElement_LIMO) node.getUserObject()).id();
  }
}

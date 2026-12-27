package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.Collections;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The packages in the tree are folded as the model says, and folding them in the tree is written to the model. */
class PackageFoldingTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private ClassmanModel_LIMO model;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Package_LIMO sales;
  private JTree tree;
  private PackageFolding folding;

  /** Bank / Billing / Core / Kunde, Sales / Order: the model is built, then the tree is made for it. A package without
   * content can't be folded, as it has nothing to hide. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    billing = model.createPackage(model.root(), "Billing");
    core = model.createPackage(billing, "Core");
    sales = model.createPackage(model.root(), "Sales");
    model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    model.createClassifier(sales, ClassKind_V001.CLASS, "Order");
    tree = new ElementTree(true);
    tree.setModel(new ModelTreeModel(model));
    folding = new PackageFolding(tree);
  }

  /** A package which the model has folded is shown folded, all others are open. */
  @Test
  void foldedPackagesAreShownFolded() {
    billing.setCollapsed(true);

    folding.showModelState();

    assertTrue(tree.isExpanded(pathOf(model.root())));
    assertFalse(tree.isExpanded(pathOf(billing)));
    assertTrue(tree.isExpanded(pathOf(sales)));
  }

  /** What is inside of a folded package is as the model says when the package is opened. */
  @Test
  void openingShowsInnerState() {
    billing.setCollapsed(true);
    core.setCollapsed(true);
    sales.setCollapsed(false);
    folding.showModelState();

    tree.expandPath(pathOf(billing));

    assertFalse(tree.isExpanded(pathOf(core)));
    assertTrue(tree.isExpanded(pathOf(sales)));
  }

  /** Showing the state of the model doesn't change it. */
  @Test
  void showingChangesNothing() {
    billing.setCollapsed(true);
    core.setCollapsed(true);

    folding.showModelState();

    assertTrue(billing.isCollapsed());
    assertTrue(core.isCollapsed());
    assertFalse(sales.isCollapsed());
  }

  /** Folding and opening a package in the tree is written to the model. */
  @Test
  void foldingIsWrittenToModel() {
    folding.showModelState();

    tree.collapsePath(pathOf(sales));
    assertTrue(sales.isCollapsed());
    tree.expandPath(pathOf(sales));
    assertFalse(sales.isCollapsed());
  }

  /** The root of the tree is the model, not a package of the file, so it has no state. */
  @Test
  void rootIsNotRemembered() {
    folding.showModelState();

    tree.collapsePath(pathOf(model.root()));

    assertFalse(model.root().isCollapsed());
  }

  /** The packages which can be seen get the state of the tree, for a model which was read anew. */
  @Test
  void viewIsWrittenToModel() {
    folding.showModelState();
    tree.collapsePath(pathOf(billing));
    billing.setCollapsed(false);
    sales.setCollapsed(true);

    folding.rememberView();

    assertTrue(billing.isCollapsed());
    assertFalse(sales.isCollapsed());
  }

  private TreePath pathOf(AbstractElement_LIMO element) {
    DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
    for (Object each : Collections.list(root.preorderEnumeration())) {
      DefaultMutableTreeNode node = (DefaultMutableTreeNode) each;
      if (node.getUserObject() == element) {
        return new TreePath(node.getPath());
      }
    }
    throw new IllegalArgumentException(element.id());
  }
}

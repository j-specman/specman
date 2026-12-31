package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Review collapses every node which has no mark below it, and leaves the ones with a mark below as they are. */
class ReviewCollapseTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private ClassmanModel_LIMO model;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Package_LIMO sales;
  private Package_LIMO archive;
  private Package_LIMO inner;
  private Classifier_LIMO customer;
  private Classifier_LIMO order;
  private JTree tree;

  /** Bank / Billing / Core / Customer (with an attribute), Sales / Order (with an attribute), Archive / Inner / Old (with
   * an attribute). Every class is opened in the tree, as if the user had looked into it. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    billing = model.createPackage(model.root(), "Billing");
    core = model.createPackage(billing, "Core");
    sales = model.createPackage(model.root(), "Sales");
    archive = model.createPackage(model.root(), "Archive");
    inner = model.createPackage(archive, "Inner");
    customer = model.createClassifier(core, ClassKind_V001.CLASS, "Customer");
    order = model.createClassifier(sales, ClassKind_V001.CLASS, "Order");
    Classifier_LIMO old = model.createClassifier(inner, ClassKind_V001.CLASS, "Old");
    model.createAttribute(customer, Visibility_V001.PRIVATE, "name", "String");
    model.createAttribute(order, Visibility_V001.PRIVATE, "date", "Date");
    model.createAttribute(old, Visibility_V001.PRIVATE, "id", "int");
    tree = new ElementTree(true);
    tree.setModel(new ModelTreeModel(model));
    new PackageFolding(tree).showModelState();
    List.of(customer, order, old).forEach(each -> tree.expandPath(pathOf(each)));
  }

  private void review() {
    new ReviewCollapse(tree).collapseUnmarked(new TreeMarks(model, diagram -> List.of(), () -> "yellow", () -> { }));
  }

  /** Packages and classes without a mark below them are collapsed, also those inside a package which is collapsed. */
  @Test
  void unmarkedNodesCollapse() {
    review();

    assertFalse(tree.isExpanded(pathOf(sales)));
    assertFalse(tree.isExpanded(pathOf(order)));
    assertFalse(tree.isExpanded(pathOf(archive)));
    assertFalse(tree.isExpanded(pathOf(inner)));
  }

  /** The path to a marked member stays open: its packages and its class. */
  @Test
  void pathToMarkStaysOpen() {
    AbstractMember_LIMO marked = customer.members().get(0);
    marked.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "pink"));

    review();

    assertTrue(tree.isExpanded(pathOf(model.root())));
    assertTrue(tree.isExpanded(pathOf(billing)));
    assertTrue(tree.isExpanded(pathOf(core)));
    assertTrue(tree.isExpanded(pathOf(customer)));
    assertFalse(tree.isExpanded(pathOf(order)));
  }

  /** A node with a mark of its own but nothing marked below it collapses, its mark shows on the node. */
  @Test
  void ownMarkAloneCollapses() {
    sales.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "yellow"));

    review();

    assertFalse(tree.isExpanded(pathOf(sales)));
  }

  /** Packages which collapse are folded in the file as well, the inner ones too. */
  @Test
  void collapsedPackagesAreKeptInModel() {
    review();

    assertTrue(sales.isCollapsed());
    assertTrue(archive.isCollapsed());
    assertTrue(inner.isCollapsed());
    assertFalse(model.root().isCollapsed());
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

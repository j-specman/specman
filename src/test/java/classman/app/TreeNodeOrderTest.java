package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The user changes the order of the packages, classes and diagrams, and puts them into other packages: by dropping, which
 * ends in {@code moveNodes}, and by Alt+Up and Alt+Down. Core has A, B and Sub, Billing has Zahlbar. */
class TreeNodeOrderTest {
  private ClassmanModel_LIMO model;
  private JTree tree;
  private ModelTreeModel treeModel;
  private ModelTreeActions actions;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Package_LIMO sub;
  private Classifier_LIMO zahlbar;
  private Classifier_LIMO a;
  private Classifier_LIMO b;
  private final List<List<?>> steps = new ArrayList<>();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    billing = model.createPackage(model.root(), "Billing");
    core = model.createPackage(model.root(), "Core");
    zahlbar = model.createClassifier(billing, ClassKind_V001.INTERFACE, "Zahlbar");
    a = model.createClassifier(core, ClassKind_V001.CLASS, "A");
    b = model.createClassifier(core, ClassKind_V001.CLASS, "B");
    sub = model.createPackage(core, "Sub");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(false);
    tree.setModel(treeModel);
    actions = new ModelTreeActions(tree, treeModel, model, warning -> true);
    model.discardHistory();
    model.addListener(changes -> steps.add(changes));
  }

  /** The nodes stand in front of the one named, the tree shows it, they stay selected, and undo is one step. */
  @Test
  void movedInFront() {
    actions.moveNodes(List.of(b), core, a);

    assertEquals(List.of(b, a, sub), core.children());
    assertEquals(List.of(b, a, sub), childrenInTree(core));
    assertEquals(List.of(b), selected());
    model.undo();
    assertEquals(List.of(a, b, sub), core.children());
    assertFalse(model.canUndo());
  }

  /** Into another package, as its last children, which is opened so that they can be seen. */
  @Test
  void movedIntoAnotherPackage() {
    actions.moveNodes(List.of(a), billing, null);

    assertEquals(List.of(zahlbar, a), billing.children());
    assertEquals(List.of(b, sub), core.children());
    assertTrue(tree.isExpanded(new TreePath(treeModel.treeNodeOf(billing).getPath())));
  }

  /** Several nodes keep the order they are given in. */
  @Test
  void severalMovedTogether() {
    actions.moveNodes(List.of(sub, a), billing, zahlbar);

    assertEquals(List.of(sub, a, zahlbar), billing.children());
    assertEquals(List.of(b), core.children());
  }

  /** A package takes what lies in it along. */
  @Test
  void packageTakesItsContentAlong() {
    actions.moveNodes(List.of(core), billing, null);

    assertEquals(List.of(zahlbar, core), billing.children());
    assertEquals(List.of(a, b, sub), core.children());
    assertEquals(List.of(billing), model.root().children());
  }

  /** Moving is not marked as a change, also while changes are tracked. */
  @Test
  void notMarkedWhileTracking() {
    model.settings().trackChanges(true);
    model.settings().chooseChangeSet("pink");

    actions.moveNodes(List.of(a), billing, null);

    assertNull(a.change.get());
  }

  /** Up and down by one place, among the children of the package. */
  @Test
  void stepWithKeys() {
    select(b);

    actions.moveSelected(-1);
    assertEquals(List.of(b, a, sub), core.children());

    actions.moveSelected(1);
    actions.moveSelected(1);
    assertEquals(List.of(a, sub, b), core.children());
    assertEquals(List.of(b), selected());
  }

  /** At the first and the last place nothing happens, and a node never leaves its package by the keys. */
  @Test
  void stayingInThePackage() {
    select(a);
    actions.moveSelected(-1);
    select(sub);
    actions.moveSelected(1);

    assertEquals(List.of(a, b, sub), core.children());
    assertEquals(0, steps.size());
  }

  /** Several nodes of a package move together by one place. */
  @Test
  void severalSteppedTogether() {
    select(a, b);

    actions.moveSelected(1);

    assertEquals(List.of(sub, a, b), core.children());
    assertEquals(List.of(a, b), selected());
  }

  /** Nodes of different packages, or the root, are not moved by the keys. */
  @Test
  void noStepForMixedSelection() {
    select(a, zahlbar);
    actions.moveSelected(1);
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(model.root()).getPath()));
    actions.moveSelected(1);

    assertEquals(List.of(a, b, sub), core.children());
    assertEquals(List.of(billing, core), model.root().children());
    assertEquals(0, steps.size());
  }

  /** What a change set has removed keeps its place, and so does what lies in a package which it has removed. */
  @Test
  void removedNodeIsNotStepped() {
    b.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "pink"));
    select(b);
    actions.moveSelected(-1);
    assertEquals(List.of(a, b, sub), core.children());

    b.change.set(null);
    core.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "pink"));
    actions.moveSelected(-1);
    assertEquals(List.of(a, b, sub), core.children());
  }

  private List<AbstractNode_LIMO> childrenInTree(Package_LIMO packageNode) {
    List<AbstractNode_LIMO> children = new ArrayList<>();
    DefaultMutableTreeNode node = treeModel.treeNodeOf(packageNode);
    for (int index = 0; index < node.getChildCount(); index++) {
      children.add((AbstractNode_LIMO) ((DefaultMutableTreeNode) node.getChildAt(index)).getUserObject());
    }
    return children;
  }

  private List<Object> selected() {
    List<Object> nodes = new ArrayList<>();
    for (TreePath path : tree.getSelectionPaths()) {
      nodes.add(((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject());
    }
    return nodes;
  }

  private void select(AbstractNode_LIMO... nodes) {
    TreePath[] paths = new TreePath[nodes.length];
    for (int index = 0; index < nodes.length; index++) {
      paths[index] = new TreePath(treeModel.treeNodeOf(nodes[index]).getPath());
    }
    tree.setSelectionPaths(paths);
  }
}

package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Creating and deleting through the tree: where new elements go, and what a deletion takes along. */
class ModelTreeActionsTest {
  private ClassmanModel_LIMO model;
  private JTree tree;
  private ModelTreeModel treeModel;
  private ModelTreeActions actions;
  private Package_LIMO core;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;
  private DeletionWarning asked;
  private boolean answer = true;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    actions = new ModelTreeActions(tree, treeModel, model, warning -> {
      asked = warning;
      return answer;
    });
  }

  /** With a package selected, the new class lies in it. */
  @Test
  void classInSelectedPackage() {
    select(core);

    actions.createClassifier(ClassKind_V001.INTERFACE);

    assertEquals("NewInterface", core.children().get(2).name.get());
    assertTrue(tree.isEditing());
  }

  /** With a class selected, the new package lies beside it. */
  @Test
  void packageBesideSelectedClass() {
    select(kunde);

    actions.createPackage();

    assertEquals("NewPackage", core.children().get(2).name.get());
  }

  /** Without a selection, the new element goes to the root. */
  @Test
  void createdInRootWithoutSelection() {
    actions.createClassifier(ClassKind_V001.ENUM);

    assertEquals("NewEnum", model.root().children().get(1).name.get());
  }

  /** The root can't be deleted. */
  @Test
  void rootCantBeDeleted() {
    select(model.root());

    assertFalse(actions.canDelete());
  }

  /** A class with a relation is deleted after the user was told, together with the relation, in one undo step. */
  @Test
  void referencedClassIsDeletedAfterConfirmation() {
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    select(kunde);

    actions.deleteSelected();

    assertEquals("Delete class \"Kunde\"?", asked.question());
    assertNull(model.find(kunde.id()));
    assertTrue(model.relations().isEmpty());
    model.undo();
    assertEquals(1, model.relations().size());
    assertEquals(2, core.children().size());
  }

  /** A relation which is selected in the tree can be deleted on its own: it goes, the classes stay, its class is selected. */
  @Test
  void selectedRelationIsDeleted() {
    Relation_LIMO relation = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(relation).getPath()));

    assertTrue(actions.canDelete());
    actions.deleteSelected();

    assertNull(model.find(relation.id()));
    assertNotNull(model.find(kunde.id()));
    assertNull(asked);
    assertEquals(kunde, ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject());
    model.undo();
    assertEquals(1, model.relations().size());
  }

  /** If the user gives up, nothing is deleted. */
  @Test
  void cancelledDeletionChangesNothing() {
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    answer = false;
    select(kunde);

    actions.deleteSelected();

    assertNotNull(model.find(kunde.id()));
    assertEquals(1, model.relations().size());
  }

  /** A class which nothing depends on is deleted without a question. */
  @Test
  void freshClassIsDeletedWithoutQuestion() {
    select(konto);

    actions.deleteSelected();

    assertNull(asked);
  }

  /** Deleting takes the node out of the model, selects its package, and is one undo step. */
  @Test
  void deleted() {
    select(konto);

    actions.deleteSelected();

    assertNull(model.find(konto.id()));
    assertEquals(1, core.children().size());
    assertEquals(core, ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject());
    model.undo();
    assertEquals(2, core.children().size());
  }

  private void select(AbstractNode_LIMO node) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(node).getPath()));
  }
}

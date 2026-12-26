package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Creating and deleting through the tree: where new elements go, and what can't be deleted. */
class ModelTreeActionsTest {
  private ClassmanModel_LIMO model;
  private JTree tree;
  private ModelTreeModel treeModel;
  private ModelTreeActions actions;
  private Package_LIMO core;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    actions = new ModelTreeActions(tree, treeModel, model);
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

  /** A class which a relation ends at, and the package around it, can't be deleted, the root never. */
  @Test
  void deleteGuard() {
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());

    select(core);
    assertFalse(actions.canDelete());
    select(kunde);
    assertFalse(actions.canDelete());
    select(model.root());
    assertFalse(actions.canDelete());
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

package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.app.tree.PendingNode;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellEditor;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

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

  /** A member which lies in a closed class in a closed package is selected, and everything above it is opened, so that
   * it can be seen. */
  @Test
  void showOpensWhatIsAboveTheElement() {
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    tree.collapseRow(0);
    assertFalse(tree.isVisible(new TreePath(treeModel.treeNodeOf(name).getPath())));

    actions.show(name);

    assertEquals(name, selectedObject());
    assertTrue(tree.isVisible(new TreePath(treeModel.treeNodeOf(name).getPath())));
  }

  /** A relation is shown like any other element: it hangs below its class. */
  @Test
  void showSelectsRelation() {
    Relation_LIMO owns = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    tree.collapseRow(0);

    actions.show(owns);

    assertEquals(owns, selectedObject());
  }

  /** A new element is only a place in the tree where the name is typed: nothing is in the model yet. */
  @Test
  void creationWaitsForTheName() {
    select(core);

    actions.createClassifier(ClassKind_V001.INTERFACE);
    flush();

    assertTrue(tree.isEditing());
    assertEquals(2, core.children().size());
    assertTrue(selectedObject() instanceof PendingNode);
    assertEquals(3, treeModel.getChildCount(treeModel.treeNodeOf(core)));
  }

  /** With a package selected, the new class lies in it once it has a name, is selected, and is one step for undo. */
  @Test
  void classInSelectedPackage() {
    select(core);
    model.discardHistory();
    actions.createClassifier(ClassKind_V001.INTERFACE);

    typeAndStop("Zahlbar");

    Classifier_LIMO created = (Classifier_LIMO) core.children().get(2);
    assertEquals("Zahlbar", created.name.get());
    assertEquals(ClassKind_V001.INTERFACE, created.kind());
    assertEquals(created, selectedObject());
    assertEquals(3, treeModel.getChildCount(treeModel.treeNodeOf(core)));
    model.undo();
    assertEquals(2, core.children().size());
    assertFalse(model.canUndo());
  }

  /** The place for the name is in view, also at the end of a long list where it would be out of sight. The tree needs a
   * screen to lay itself out. */
  @Test
  void placeForNameIsInView() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the tree is laid out only when it is shown");
    for (int i = 0; i < 40; i++) {
      model.createClassifier(core, ClassKind_V001.CLASS, "Class" + i);
    }
    JFrame frame = new JFrame();
    frame.add(new JScrollPane(tree));
    frame.setSize(300, 200);
    frame.setVisible(true);
    try {
      tree.expandRow(1);
      select(core);
      flush();

      actions.createClassifier(ClassKind_V001.CLASS);
      flush();
      flush();

      Rectangle place = tree.getPathBounds(tree.getSelectionPath());
      assertTrue(tree.getVisibleRect().contains(place), tree.getVisibleRect() + " " + place);
      assertTrue(tree.isEditing());
    }
    finally {
      frame.dispose();
    }
  }

  /** If the name is still empty when the user is done, there is no element, and no trace of it. */
  @Test
  void emptyNameMakesNothing() {
    select(core);
    model.discardHistory();
    actions.createClassifier(ClassKind_V001.CLASS);

    typeAndStop("  ");

    assertEquals(2, core.children().size());
    assertEquals(2, treeModel.getChildCount(treeModel.treeNodeOf(core)));
    assertFalse(tree.isEditing());
    assertFalse(model.canUndo());
  }

  /** If the user gives up, there is no element either. */
  @Test
  void givingUpMakesNothing() throws Exception {
    select(core);
    model.discardHistory();
    actions.createPackage();
    flush();

    onEventThread(tree::cancelEditing);
    flush();

    assertEquals(2, core.children().size());
    assertEquals(2, treeModel.getChildCount(treeModel.treeNodeOf(core)));
    assertFalse(model.canUndo());
  }

  /** Something new can only be made in a package, not next to a class or a diagram, which would make it a sister of it. */
  @Test
  void creatingOnlyInPackages() {
    select(core);
    assertTrue(actions.canCreate());

    select(kunde);
    assertFalse(actions.canCreate());
  }

  /** Without a selection, the new element goes to the root. */
  @Test
  void createdInRootWithoutSelection() {
    actions.createClassifier(ClassKind_V001.ENUM);

    typeAndStop("Color");

    assertEquals("Color", model.root().children().get(1).name.get());
  }

  /** A new class diagram lies in the selected package, is empty but readable, and carries its own ID and the name
   * which was typed. */
  @Test
  void newClassDiagram() throws Exception {
    select(core);
    actions.createClassDiagram();

    typeAndStop("Overview");

    Diagram_LIMO created = (Diagram_LIMO) core.children().get(2);
    assertEquals("Overview", created.name.get());
    assertEquals(CLASS_KIND, created.kind());
    ClassDiagramModel_V001 source = new ClassDiagramParser_V001().parse(created.source.get());
    assertEquals(created.id(), source.id);
    assertEquals("Overview", source.name);
    assertTrue(source.elements.isEmpty());
  }

  /** A new sketch diagram lies in the selected package, is empty but readable, and carries its own ID and the name
   * which was typed. */
  @Test
  void newSketchDiagram() throws Exception {
    select(core);
    actions.createSketchDiagram();

    typeAndStop("Idea");

    Diagram_LIMO created = (Diagram_LIMO) core.children().get(2);
    assertEquals("Idea", created.name.get());
    assertEquals(SKETCH_KIND, created.kind());
    SketchDiagramModel_V001 source = new SketchDiagramParser_V001().parse(created.source.get());
    assertEquals(created.id(), source.id);
    assertEquals("Idea", source.name);
    assertTrue(source.elements.isEmpty());
  }

  /** A diagram which the user has made is shown at once, whatever its kind, and none is shown for an empty name. */
  @Test
  void newDiagramIsOpened() {
    List<Diagram_LIMO> opened = new ArrayList<>();
    actions.whenDiagramCreated(opened::add);
    select(core);

    actions.createSequenceDiagram();
    typeAndStop("Flow");
    select(core);
    actions.createClassDiagram();
    typeAndStop("Overview");
    select(core);
    actions.createClassDiagram();
    typeAndStop("");

    assertEquals(List.of("Flow", "Overview"), opened.stream().map(diagram -> diagram.name.get()).toList());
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

  /** While changes are tracked a new element is marked as added, in the same step as its creation. */
  @Test
  void createdWhileTracking() {
    model.settings().trackChanges(true);
    model.settings().chooseChangeSet("pink");
    select(core);
    model.discardHistory();
    actions.createClassifier(ClassKind_V001.INTERFACE);

    typeAndStop("Zahlbar");

    Classifier_LIMO created = (Classifier_LIMO) core.children().get(2);
    assertEquals("pink", created.change.get().changeSet);
    assertEquals(ChangeType_V001.ADDED, created.change.get().type);
    model.undo();
    assertEquals(2, core.children().size());
    assertFalse(model.canUndo());
  }

  /** A new name is a change of the name with the old one as backup, which goes away if the old name comes back. An
   * element which a change set has added is renamed without a mark. */
  @Test
  void renamedWhileTracking() {
    model.settings().trackChanges(true);

    rename(kunde, "Customer");
    assertEquals("Customer", kunde.name.get());
    assertEquals("Kunde", kunde.nameChange.get().backup);
    assertEquals("yellow", kunde.nameChange.get().changeSet);
    rename(kunde, "Client");
    assertEquals("Kunde", kunde.nameChange.get().backup);
    rename(kunde, "Kunde");
    assertNull(kunde.nameChange.get());

    konto.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "yellow"));
    rename(konto, "Account");
    assertEquals("Account", konto.name.get());
    assertNull(konto.nameChange.get());
  }

  /** Without tracking a new name is just a new name. */
  @Test
  void renamedWithoutTracking() {
    rename(kunde, "Customer");

    assertEquals("Customer", kunde.name.get());
    assertNull(kunde.nameChange.get());
  }

  /** While changes are tracked a deleted package is marked as removed with everything in it and everything which would
   * go with it, and nothing is deleted. It is one step for undo. */
  @Test
  void deletedWhileTracking() {
    Relation_LIMO owns = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    model.settings().trackChanges(true);
    select(core);
    model.discardHistory();

    actions.deleteSelected();

    for (AbstractElement_LIMO element : List.of(core, kunde, konto, owns, name)) {
      assertEquals(ChangeType_V001.REMOVED, element.change.get().type, element.id());
    }
    assertNotNull(model.find(kunde.id()));
    model.undo();
    for (AbstractElement_LIMO element : List.of(core, kunde, konto, owns, name)) {
      assertNull(element.change.get(), element.id());
    }
    assertFalse(model.canUndo());
  }

  /** A class which a change set has added goes for real when it is deleted, and one which is removed already stays as
   * it is. */
  @Test
  void deletedAddedAndRemovedWhileTracking() {
    model.settings().trackChanges(true);
    kunde.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "yellow"));
    konto.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "pink"));

    select(kunde);
    actions.deleteSelected();
    select(konto);
    actions.deleteSelected();

    assertNull(model.find(kunde.id()));
    assertEquals("pink", konto.change.get().changeSet);
  }

  private void rename(AbstractNode_LIMO node, String newName) {
    treeModel.valueForPathChanged(new TreePath(treeModel.treeNodeOf(node).getPath()), newName);
  }

  /** Types the text into the field which the user types the name into, and ends the editing as RETURN does. */
  private void typeAndStop(String text) {
    flush();
    DefaultTreeCellEditor editor = (DefaultTreeCellEditor) tree.getCellEditor();
    TreePath path = tree.getEditingPath();
    Component container = editor.getTreeCellEditorComponent(tree, path.getLastPathComponent(), true, false, true,
      tree.getRowForPath(path));
    textFieldIn(container).setText(text);
    onEventThread(tree::stopEditing);
  }

  /** Runs the call on the event thread, where the tree and what it starts for later belong together. */
  private static void onEventThread(Runnable call) {
    try {
      SwingUtilities.invokeAndWait(call);
    }
    catch (InterruptedException | InvocationTargetException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Lets what the actions have put off for later run, as the event queue does after them. */
  private static void flush() {
    try {
      SwingUtilities.invokeAndWait(() -> { });
    }
    catch (InterruptedException | InvocationTargetException e) {
      throw new IllegalStateException(e);
    }
  }

  private static JTextField textFieldIn(Component component) {
    if (component instanceof JTextField field) {
      return field;
    }
    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        JTextField found = textFieldIn(child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private Object selectedObject() {
    return ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject();
  }

  private void select(AbstractNode_LIMO node) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(node).getPath()));
  }
}

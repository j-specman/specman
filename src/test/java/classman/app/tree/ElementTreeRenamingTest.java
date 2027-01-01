package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** The names in the tree are typed after a double click on a package or class, or when the menu asks for it, and not when
 * a selected node is clicked and left alone. The tree handles the mouse with the data of the screen, so these tests are
 * skipped without one. */
class ElementTreeRenamingTest {
  private static final int SLOW_CLICK_WAIT_MS = 1600;

  private ModelTreeModel treeModel;
  private ElementTree tree;
  private Package_LIMO core;
  private Classifier_LIMO kunde;
  private Diagram_LIMO overview;

  @BeforeEach
  void setUp() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the tree handles the mouse with the data of the screen");
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    overview = model.createDiagram(core, CLASS_KIND, "Overview", "classdiagram {\n}");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    tree.expandRow(0);
    tree.expandRow(1);
    tree.setSize(400, 400);
  }

  /** Clicking a selected class and waiting doesn't start the editing, as it does in an ordinary tree. */
  @Test
  void slowClickDoesNotRename() throws Exception {
    tree.setSelectionPath(pathOf(kunde));

    mouse(MouseEvent.MOUSE_PRESSED, kunde, 1);
    mouse(MouseEvent.MOUSE_RELEASED, kunde, 1);
    mouse(MouseEvent.MOUSE_CLICKED, kunde, 1);
    Thread.sleep(SLOW_CLICK_WAIT_MS);
    SwingUtilities.invokeAndWait(() -> { });

    assertFalse(tree.isEditing());
  }

  /** A double click on a class lets the user type its name. */
  @Test
  void doubleClickRenamesClass() {
    mouse(MouseEvent.MOUSE_CLICKED, kunde, 2);

    assertTrue(tree.isEditing());
  }

  /** A double click on a package lets the user type its name, and doesn't fold it. */
  @Test
  void doubleClickRenamesPackage() {
    mouse(MouseEvent.MOUSE_PRESSED, core, 2);
    mouse(MouseEvent.MOUSE_CLICKED, core, 2);

    assertTrue(tree.isEditing());
    assertTrue(tree.isExpanded(pathOf(core)));
  }

  /** A double click on the icon of a diagram opens it, so it doesn't start the editing. */
  @Test
  void doubleClickOnDiagramIconDoesNotRename() {
    mouse(MouseEvent.MOUSE_CLICKED, overview, 2);

    assertFalse(tree.isEditing());
  }

  /** A double click on the name of a diagram lets the user type the name, as for a class. */
  @Test
  void doubleClickOnDiagramNameRenames() {
    Rectangle bounds = tree.getPathBounds(pathOf(overview));
    tree.dispatchEvent(new MouseEvent(tree, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
      InputEvent.BUTTON1_DOWN_MASK, bounds.x + bounds.width - 5, bounds.y + bounds.height / 2, 2, false, MouseEvent.BUTTON1));

    assertTrue(tree.isEditing());
  }

  /** The menu asks the tree for the editing, which works for every node. */
  @Test
  void askedEditingWorksForDiagram() {
    tree.startEditingAtPath(pathOf(overview));

    assertTrue(tree.isEditing());
  }

  private TreePath pathOf(Object element) {
    return new TreePath(treeModel.treeNodeOf((AbstractElement_LIMO) element).getPath());
  }

  private void mouse(int id, Object element, int clickCount) {
    Rectangle bounds = tree.getPathBounds(pathOf(element));
    tree.dispatchEvent(new MouseEvent(tree, id, System.currentTimeMillis(), InputEvent.BUTTON1_DOWN_MASK,
      bounds.x + 5, bounds.y + bounds.height / 2, clickCount, false, MouseEvent.BUTTON1));
  }
}

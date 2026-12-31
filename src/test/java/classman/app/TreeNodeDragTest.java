package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** The selection of the model tree when the mouse is pressed on classes: what is dragged is what the user selected. The
 * drag itself, with its window, needs a screen, and so does the tree when it handles the mouse: the tests are skipped
 * without one. */
class TreeNodeDragTest {
  private ClassmanModel_LIMO model;
  private ModelTreeModel treeModel;
  private ElementTree tree;
  private Classifier_LIMO a;
  private Classifier_LIMO b;
  private Classifier_LIMO c;

  @BeforeEach
  void setUp() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the tree handles the mouse with the data of the screen");
    model = new ClassmanModel_LIMO("Shop", new Random(7));
    Package_LIMO core = model.createPackage(model.root(), "Core");
    a = model.createClassifier(core, ClassKind_V001.CLASS, "A");
    b = model.createClassifier(core, ClassKind_V001.CLASS, "B");
    c = model.createClassifier(core, ClassKind_V001.CLASS, "C");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    tree.expandRow(0);
    tree.expandRow(1);
    tree.setSize(400, 400);
    new TreeNodeDrag(tree, () -> null, (nodes, screenPoint) -> { });
  }

  /** A press on one of several selected classes keeps them all selected, for the drag. */
  @Test
  void pressKeepsSelectionOfSeveral() {
    select(a, b);

    press(b, 0);

    assertEquals(List.of(a, b), selectedClasses());
  }

  /** A click on one of several selected classes, without a drag, selects that one only. */
  @Test
  void clickOnOneOfSeveralSelectsIt() {
    select(a, b);

    press(b, 0);
    release(b);

    assertEquals(List.of(b), selectedClasses());
  }

  /** A press on a class which isn't selected selects it, like it always did. */
  @Test
  void pressOnOtherClassSelectsIt() {
    select(a, b);

    press(c, 0);

    assertEquals(List.of(c), selectedClasses());
  }

  /** With Ctrl, the press changes the selection as the tree does: the class is added. */
  @Test
  void ctrlPressAddsToSelection() {
    select(a);

    press(c, InputEvent.CTRL_DOWN_MASK);

    assertEquals(List.of(a, c), selectedClasses());
  }

  private void select(Classifier_LIMO... classes) {
    TreePath[] paths = new TreePath[classes.length];
    for (int i = 0; i < classes.length; i++) {
      paths[i] = new TreePath(treeModel.treeNodeOf(classes[i]).getPath());
    }
    tree.setSelectionPaths(paths);
  }

  private List<Classifier_LIMO> selectedClasses() {
    return List.of(tree.getSelectionPaths()).stream()
      .map(path -> (Classifier_LIMO) ((DefaultMutableTreeNode) path.getLastPathComponent())
        .getUserObject()).sorted((x, y) -> x.name.get().compareTo(y.name.get())).toList();
  }

  private void press(Classifier_LIMO target, int modifiers) {
    dispatch(MouseEvent.MOUSE_PRESSED, target, modifiers);
  }

  private void release(Classifier_LIMO target) {
    dispatch(MouseEvent.MOUSE_RELEASED, target, 0);
  }

  private void dispatch(int id, Classifier_LIMO target, int modifiers) {
    Rectangle bounds = tree.getPathBounds(new TreePath(treeModel.treeNodeOf(target).getPath()));
    tree.dispatchEvent(new MouseEvent(tree, id, System.currentTimeMillis(), modifiers | InputEvent.BUTTON1_DOWN_MASK,
      bounds.x + 5, bounds.y + bounds.height / 2, 1, false, MouseEvent.BUTTON1));
  }
}

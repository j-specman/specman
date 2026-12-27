package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ProfileTreeModel;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** A double click on a stereotype of the profile shows its properties, and doesn't let the user type its name: for that
 * there is the menu. The tree handles the mouse with the data of the screen, so these tests are skipped without one. */
class DoubleClickOpenerTest {
  private ElementTree tree;
  private ProfileTreeModel treeModel;
  private Stereotype_LIMO entity;
  private final List<Stereotype_LIMO> opened = new ArrayList<>();

  @BeforeEach
  void setUp() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the tree handles the mouse with the data of the screen");
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    treeModel = new ProfileTreeModel(model, "Profile");
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    tree.setSize(400, 400);
    tree.addMouseListener(new DoubleClickOpener<>(tree, Stereotype_LIMO.class, opened::add));
  }

  @Test
  void doubleClickOnStereotypeOpensItAndDoesNotRename() {
    click(pathOfEntity(), 2);

    assertEquals(List.of(entity), opened);
    assertFalse(tree.isEditing());
  }

  @Test
  void singleClickDoesNothing() {
    click(pathOfEntity(), 1);

    assertTrue(opened.isEmpty());
  }

  @Test
  void doubleClickOnProfileNodeDoesNothing() {
    click(new TreePath(((DefaultMutableTreeNode) treeModel.getRoot()).getPath()), 2);

    assertTrue(opened.isEmpty());
  }

  private TreePath pathOfEntity() {
    return new TreePath(treeModel.treeNodeOf(entity).getPath());
  }

  private void click(TreePath path, int clickCount) {
    Rectangle bounds = tree.getPathBounds(path);
    tree.dispatchEvent(new MouseEvent(tree, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
      InputEvent.BUTTON1_DOWN_MASK, bounds.x + 5, bounds.y + bounds.height / 2, clickCount, false, MouseEvent.BUTTON1));
  }
}

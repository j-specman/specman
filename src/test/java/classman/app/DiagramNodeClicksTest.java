package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.tree.TreePath;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** A double click on the icon of a diagram in the model tree opens it, one on its name lets the user type the name. The
 * tree handles the mouse with the data of the screen, so these tests are skipped without one. */
class DiagramNodeClicksTest {
  private ElementTree tree;
  private ModelTreeModel treeModel;
  private Diagram_LIMO overview;
  private final List<Diagram_LIMO> opened = new ArrayList<>();

  @BeforeEach
  void setUp() {
    assumeFalse(GraphicsEnvironment.isHeadless(), "the tree handles the mouse with the data of the screen");
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    overview = model.createDiagram(model.root(), CLASS_KIND, "Overview", "classdiagram {\n}");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    tree.expandRow(0);
    tree.setSize(400, 400);
    tree.addMouseListener(new DoubleClickOpener<>(tree, Diagram_LIMO.class, opened::add, tree::isOnIconAt));
  }

  /** On the icon, the diagram is opened and the name isn't edited. */
  @Test
  void doubleClickOnIconOpens() {
    click(bounds().x + 5);

    assertEquals(List.of(overview), opened);
    assertFalse(tree.isEditing());
  }

  /** On the name, the name is edited and the diagram isn't opened. */
  @Test
  void doubleClickOnNameRenames() {
    click(bounds().x + bounds().width - 5);

    assertTrue(opened.isEmpty());
    assertTrue(tree.isEditing());
  }

  private Rectangle bounds() {
    return tree.getPathBounds(new TreePath(treeModel.treeNodeOf(overview).getPath()));
  }

  private void click(int x) {
    Rectangle bounds = bounds();
    tree.dispatchEvent(new MouseEvent(tree, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
      InputEvent.BUTTON1_DOWN_MASK, x, bounds.y + bounds.height / 2, 2, false, MouseEvent.BUTTON1));
  }
}

package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where nodes which are dragged over the model tree would be put, from the point of the mouse in a row. The tree shows
 * Bank with Billing (Zahlbar) and Core (A, B, Sub), all open. */
class NodeDropTargetsTest {
  private static final double UPPER = 0.1;
  private static final double MIDDLE = 0.5;
  private static final double LOWER = 0.9;

  private ModelTreeModel treeModel;
  private JTree tree;
  private Package_LIMO root;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Package_LIMO sub;
  private Classifier_LIMO zahlbar;
  private Classifier_LIMO a;
  private Classifier_LIMO b;
  private Attribute_LIMO amount;
  private NodeDropTargets targets;

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    root = model.root();
    billing = model.createPackage(root, "Billing");
    core = model.createPackage(root, "Core");
    zahlbar = model.createClassifier(billing, ClassKind_V001.INTERFACE, "Zahlbar");
    amount = model.createAttribute(zahlbar, Visibility_V001.PRIVATE, "amount", "int");
    a = model.createClassifier(core, ClassKind_V001.CLASS, "A");
    b = model.createClassifier(core, ClassKind_V001.CLASS, "B");
    sub = model.createPackage(core, "Sub");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(false);
    tree.setModel(treeModel);
    expandPackages();
    tree.setSize(400, 400);
    targets = new NodeDropTargets(tree, element -> false);
  }

  /** The upper half of a class is the place in front of it, the lower half the place behind it, which is in front of the
   * next one. */
  @Test
  void classHalves() {
    NodeDropTarget before = find(a, UPPER, sub);
    NodeDropTarget behind = find(a, LOWER, sub);

    assertEquals(List.of(core, a), List.of(before.parent(), before.before()));
    assertEquals(List.of(core, b), List.of(behind.parent(), behind.before()));
  }

  /** Behind the last child of a package is the end of the package. */
  @Test
  void behindLastChild() {
    NodeDropTarget target = find(sub, LOWER, a);

    assertSame(core, target.parent());
    assertNull(target.before());
    assertFalse(target.isOutline());
  }

  /** In the middle of the row of a package the nodes go into it, as its last children, and the row is framed. */
  @Test
  void middleOfPackageIsInto() {
    NodeDropTarget target = find(billing, MIDDLE, a);

    assertSame(billing, target.parent());
    assertNull(target.before());
    assertTrue(target.isOutline());
  }

  /** The place in front of a package is the place in front of it, in its own package. */
  @Test
  void upperEdgeOfPackage() {
    NodeDropTarget target = find(core, UPPER, a);

    assertSame(root, target.parent());
    assertSame(core, target.before());
  }

  /** Behind an open package which has children is the place in front of its first child, since that is where the line
   * is. */
  @Test
  void lowerEdgeOfOpenPackage() {
    NodeDropTarget target = find(billing, LOWER, a);

    assertSame(billing, target.parent());
    assertSame(zahlbar, target.before());
  }

  /** A package which is closed or has nothing in it is passed by: behind it is the place behind it. */
  @Test
  void lowerEdgeOfEmptyPackage() {
    NodeDropTarget target = find(sub, LOWER, b);

    assertSame(core, target.parent());
    assertNull(target.before());
  }

  /** Over a member of a class the place is behind the class. */
  @Test
  void memberMeansBehindItsClass() {
    NodeDropTarget target = find(amount, UPPER, a);

    assertSame(billing, target.parent());
    assertNull(target.before());
  }

  /** The root can only be dropped into. */
  @Test
  void rootIsOnlyIntoPlace() {
    NodeDropTarget upper = find(root, UPPER, a);
    NodeDropTarget lower = find(root, LOWER, a);

    assertSame(root, upper.parent());
    assertNull(upper.before());
    assertSame(root, lower.parent());
  }

  /** Where the order stays the same there is no place: in front of itself, in front of the next one, behind itself. */
  @Test
  void noPlaceWhereNothingChanges() {
    assertNull(find(a, UPPER, a));
    assertNull(find(b, UPPER, a));
    assertNull(find(a, LOWER, a));
  }

  /** The place in front of or behind a dragged node is no place: with several dragged, the next one which isn't dragged
   * counts. */
  @Test
  void severalDraggedNodes() {
    NodeDropTarget target = findFor(b, UPPER, List.of(a, b));

    assertNull(target);
    NodeDropTarget moved = findFor(sub, LOWER, List.of(a, b));
    assertSame(core, moved.parent());
    assertNull(moved.before());
  }

  /** A package doesn't go into itself or into a package inside of it. */
  @Test
  void packageNotIntoItself() {
    assertNull(findFor(core, MIDDLE, List.of(core)));
    assertNull(findFor(sub, MIDDLE, List.of(core)));
    assertNull(findFor(a, LOWER, List.of(core)));
    assertNotNull(findFor(billing, MIDDLE, List.of(core)));
  }

  /** What a change set has removed can't be moved, and nothing can be moved into it. */
  @Test
  void lockedElements() {
    NodeDropTargets locking = lockingOut(a);
    assertNull(locking.find(pointIn(billing, MIDDLE), List.of(a)));
    assertNotNull(locking.find(pointIn(billing, MIDDLE), List.of(b)));

    NodeDropTargets lockingPackage = lockingOut(billing);
    assertNull(lockingPackage.find(pointIn(billing, MIDDLE), List.of(b)));
    assertNull(lockingPackage.find(pointIn(zahlbar, UPPER), List.of(b)));
  }

  private NodeDropTargets lockingOut(AbstractElement_LIMO locked) {
    Predicate<AbstractElement_LIMO> isLocked = element -> element == locked;
    return new NodeDropTargets(tree, isLocked);
  }

  private NodeDropTarget find(AbstractElement_LIMO row, double fraction, AbstractNode_LIMO dragged) {
    return findFor(row, fraction, List.of(dragged));
  }

  private NodeDropTarget findFor(AbstractElement_LIMO row, double fraction, List<AbstractNode_LIMO> dragged) {
    return targets.find(pointIn(row, fraction), dragged);
  }

  /** @return a point in the row of the element, at the part of the height of the row which the fraction says */
  private Point pointIn(AbstractElement_LIMO element, double fraction) {
    DefaultMutableTreeNode node = treeModel.treeNodeOf(element);
    Rectangle bounds = tree.getRowBounds(tree.getRowForPath(new TreePath(node.getPath())));
    return new Point(bounds.x + 5, bounds.y + (int) (bounds.height * fraction));
  }

  private void expandPackages() {
    for (AbstractElement_LIMO element : List.of(root, billing, core, zahlbar)) {
      tree.expandPath(new TreePath(treeModel.treeNodeOf(element).getPath()));
    }
  }
}

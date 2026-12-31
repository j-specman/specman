package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The user changes the order of the attributes and the methods of a class in the model tree. */
class TreeMemberOrderTest {
  private ClassmanModel_LIMO model;
  private JTree tree;
  private ModelTreeModel treeModel;
  private ModelTreeActions actions;
  private Classifier_LIMO kunde;
  private DefaultMutableTreeNode kundeNode;
  private Attribute_LIMO a;
  private Attribute_LIMO b;
  private Attribute_LIMO c;
  private Method_LIMO first;
  private Method_LIMO second;
  private final List<List<?>> steps = new ArrayList<>();

  /** Kunde has the attributes a, b, c and the methods first, second, and a relation to Konto, which stands last. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    Package_LIMO core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    Classifier_LIMO konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    a = model.createAttribute(kunde, Visibility_V001.PRIVATE, "a", "int");
    first = model.createMethod(kunde, Visibility_V001.PUBLIC, "first", "void");
    b = model.createAttribute(kunde, Visibility_V001.PRIVATE, "b", "int");
    second = model.createMethod(kunde, Visibility_V001.PUBLIC, "second", "void");
    c = model.createAttribute(kunde, Visibility_V001.PRIVATE, "c", "int");
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(false);
    tree.setModel(treeModel);
    actions = new ModelTreeActions(tree, treeModel, model, warning -> true);
    kundeNode = treeModel.treeNodeOf(kunde);
    model.discardHistory();
    model.addListener(changes -> steps.add(changes));
  }

  /** A drop between the children of the class means a place among the members of the same kind. The tree children are
   * a, b, c, first, second and the relation. */
  @Test
  void placeOfDrop() {
    assertEquals(0, MemberPlaces.placeOfDrop(kundeNode, a, 0));
    assertEquals(1, MemberPlaces.placeOfDrop(kundeNode, a, 2));
    assertEquals(2, MemberPlaces.placeOfDrop(kundeNode, a, 3));
    assertEquals(0, MemberPlaces.placeOfDrop(kundeNode, c, 0));
    assertEquals(2, MemberPlaces.placeOfDrop(kundeNode, c, 3));
    assertEquals(0, MemberPlaces.placeOfDrop(kundeNode, second, 3));
    assertEquals(1, MemberPlaces.placeOfDrop(kundeNode, second, 5));
  }

  /** The member stays in its block: no place in the other block, behind it, or before it. */
  @Test
  void noPlaceOutsideTheBlock() {
    assertEquals(-1, MemberPlaces.placeOfDrop(kundeNode, a, 4));
    assertEquals(-1, MemberPlaces.placeOfDrop(kundeNode, a, 6));
    assertEquals(-1, MemberPlaces.placeOfDrop(kundeNode, second, 2));
    assertEquals(-1, MemberPlaces.placeOfDrop(kundeNode, second, 6));
  }

  /** A drop where the member stands already means its own place. */
  @Test
  void placeOfDropOnItself() {
    assertEquals(MemberPlaces.placeOf(b), MemberPlaces.placeOfDrop(kundeNode, b, 1));
    assertEquals(MemberPlaces.placeOf(b), MemberPlaces.placeOfDrop(kundeNode, b, 2));
  }

  /** The members are put in the new order, the tree shows it, the member stays selected, and undo is one step. */
  @Test
  void movedToAnotherPlace() {
    actions.moveMember(a, 2);

    assertEquals(List.of("b", "c", "a"), names(kunde.attributes()));
    assertEquals(List.of("first", "second"), names(kunde.methods()));
    assertEquals(List.of(b, c, a, first, second), childrenOf(kundeNode).subList(0, 5));
    assertSame(a, selectedObject());
    model.undo();
    assertEquals(List.of("a", "b", "c"), names(kunde.attributes()));
  }

  /** A method moves among the methods only, and the attributes keep their places. */
  @Test
  void methodMovedAmongMethods() {
    actions.moveMember(second, 0);

    assertEquals(List.of("second", "first"), names(kunde.methods()));
    assertEquals(List.of("a", "b", "c"), names(kunde.attributes()));
  }

  /** The class keeps its members in one list, mixed as they were made. A move changes the order of the kind, and no
   * member of the other kind is put in front of another. */
  @Test
  void otherKindKeepsItsOrder() {
    actions.moveMember(c, 0);

    assertEquals(List.of("c", "a", "b"), names(kunde.attributes()));
    assertEquals(List.of("first", "second"), names(kunde.methods()));
    assertEquals(List.of(c, a, first, b, second), kunde.members());
  }

  /** A member which is put where it is already makes no step. */
  @Test
  void stayingPutIsNoStep() {
    actions.moveMember(b, 1);

    assertEquals(0, steps.size());
    assertFalse(model.canUndo());
  }

  /** Up and down by one place; at the first and the last place nothing happens. */
  @Test
  void stepWithKeys() {
    select(b);

    actions.moveSelectedMember(-1);
    assertEquals(List.of("b", "a", "c"), names(kunde.attributes()));
    int stepsSoFar = steps.size();

    actions.moveSelectedMember(-1);
    assertEquals(List.of("b", "a", "c"), names(kunde.attributes()));
    assertEquals(stepsSoFar, steps.size());

    actions.moveSelectedMember(1);
    assertEquals(List.of("a", "b", "c"), names(kunde.attributes()));
    assertSame(b, selectedObject());
  }

  /** Nothing moves if no member is selected, or the selection is more than one node. */
  @Test
  void onlyASingleMemberMoves() {
    select(kunde);
    actions.moveSelectedMember(1);
    tree.setSelectionPaths(new TreePath[] {pathOf(a), pathOf(b)});
    actions.moveSelectedMember(1);

    assertNull(actions.selectedMember());
    assertEquals(List.of("a", "b", "c"), names(kunde.attributes()));
  }

  /** A class which a change set has removed keeps its order. */
  @Test
  void removedClassKeepsItsOrder() {
    kunde.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "pink"));

    assertFalse(actions.canReorder(a));
    actions.moveMember(a, 2);

    assertEquals(List.of("a", "b", "c"), names(kunde.attributes()));
  }

  /** While changes are tracked the order can be changed, and it is not marked as a change. */
  @Test
  void orderIsNotMarkedWhileTracking() {
    model.settings().trackChanges(true);
    model.settings().chooseChangeSet("pink");

    assertTrue(actions.canReorder(a));
    actions.moveMember(a, 2);

    assertEquals(List.of("b", "c", "a"), names(kunde.attributes()));
    assertNull(a.change.get());
    assertNull(kunde.change.get());
  }

  private static List<String> names(List<? extends AbstractMember_LIMO> members) {
    List<String> names = new ArrayList<>();
    for (AbstractMember_LIMO member : members) {
      names.add(member.name.get());
    }
    return names;
  }

  private static List<Object> childrenOf(DefaultMutableTreeNode node) {
    List<Object> children = new ArrayList<>();
    for (int index = 0; index < node.getChildCount(); index++) {
      children.add(((DefaultMutableTreeNode) node.getChildAt(index)).getUserObject());
    }
    return children;
  }

  private Object selectedObject() {
    return ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject();
  }

  private TreePath pathOf(Object element) {
    return new TreePath(treeModel.treeNodeOf((AbstractElement_LIMO) element).getPath());
  }

  private void select(Object element) {
    tree.setSelectionPath(pathOf(element));
  }
}

package classman.app.tree;

import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Info_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** The trees follow the live model: what the model tells is what the trees tell their views, in the right places. */
class ModelTreeModelTest {
  private final RecordingTreeListener listener = new RecordingTreeListener();
  private ClassmanModel_LIMO model;
  private ModelTreeModel tree;
  private Package_LIMO billing;
  private Package_LIMO core;
  private Classifier_LIMO kunde;
  private Classifier_LIMO konto;

  /** Bank / Billing, Core / Kunde, Konto: the tree is made from a model which is complete already. */
  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    billing = model.createPackage(model.root(), "Billing");
    core = model.createPackage(model.root(), "Core");
    kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    tree = new ModelTreeModel(model);
    tree.addTreeModelListener(listener);
  }

  /** The tree has the packages and classes of the model, below the root. */
  @Test
  void initialStructure() {
    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "Konto"), textsInTreeOrder());
    assertSame(kunde, tree.treeNodeOf(kunde).getUserObject());
  }

  /** A new name is told for exactly the node of the element. */
  @Test
  void renamed() {
    kunde.name.set("Customer");

    assertEquals(List.of("CHANGED Customer"), listener.events);
  }

  /** The name of the model is the name of the root, which is told without a child. */
  @Test
  void renamedModel() {
    model.root().name.set("Credit");

    assertEquals(List.of("CHANGED Credit"), listener.events);
  }

  /** A name typed into the tree goes to the model, is one undo step there, and an empty name is refused. */
  @Test
  void renamedInPlace() {
    TreePath path = new TreePath(tree.treeNodeOf(kunde).getPath());

    tree.valueForPathChanged(path, "  Customer ");
    tree.valueForPathChanged(path, "   ");

    assertEquals("Customer", kunde.name.get());
    assertEquals(List.of("CHANGED Customer"), listener.events);
    model.undo();
    assertEquals("Kunde", kunde.name.get());
  }

  /** A new node is inserted where the model has put it. */
  @Test
  void created() {
    model.createClassifier(billing, ClassKind_V001.INTERFACE, "Zahlbar");

    assertEquals(List.of("INSERTED Zahlbar in Billing at [0]"), listener.events);
    assertEquals(List.of("Bank", "Billing", "Zahlbar", "Core", "Kunde", "Konto"), textsInTreeOrder());
  }

  /** A removed package takes its subtree out, and undo puts it back in the same place with its content. */
  @Test
  void removedAndRestored() {
    model.remove(core);

    assertEquals(List.of("REMOVED Core in Bank at [1]"), listener.events);
    assertEquals(List.of("Bank", "Billing"), textsInTreeOrder());
    assertNull(tree.treeNodeOf(kunde));
    model.undo();
    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "Konto"), textsInTreeOrder());
    assertSame(kunde, tree.treeNodeOf(kunde).getUserObject());
  }

  /** A move is told as a removal and an insertion, which the tree applies one after the other. */
  @Test
  void moved() {
    model.move(kunde, billing, 0);

    assertEquals(List.of("REMOVED Kunde in Core at [0]", "INSERTED Kunde in Billing at [0]"), listener.events);
    assertEquals(List.of("Bank", "Billing", "Kunde", "Core", "Konto"), textsInTreeOrder());
  }

  /** Composed removals are applied in the order they happened. */
  @Test
  void composedRemoval() {
    model.compose(() -> {
      model.remove(kunde);
      model.remove(konto);
    });

    assertEquals(List.of("REMOVED Kunde in Core at [0]", "REMOVED Konto in Core at [0]"), listener.events);
    assertEquals(List.of("Bank", "Billing", "Core"), textsInTreeOrder());
  }

  /** The members of a class stand below it as the box of the class writes them, and follow the model. */
  @Test
  void members() {
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    Method_LIMO open = model.createMethod(kunde, Visibility_V001.PUBLIC, "open", "Konto");
    open.parameters.set(List.of(new Info_LIMO("title: String"), new Info_LIMO("limit: int")));
    treeOfCurrentModel();

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "-name : String", "+open(title: String, limit: int) : Konto",
      "Konto"), textsInTreeOrder());

    Attribute_LIMO age = model.createAttribute(kunde, Visibility_V001.PUBLIC, "age", "int");
    name.name.set("fullName");
    model.moveMember(age, 0);
    model.removeMember(open);

    assertEquals(List.of("INSERTED +age : int in Kunde at [1]", "CHANGED -fullName : String",
      "REMOVED +age : int in Kunde at [1]", "INSERTED +age : int in Kunde at [0]", "REMOVED +open(title: String, limit: int) : Konto in Kunde at [2]"),
      listener.events);
    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "+age : int", "-fullName : String", "Konto"),
      textsInTreeOrder());
  }

  /** Attributes, methods and relations stand in blocks below their class, whatever the order they were made in, and
   * what is made later goes to the end of its own block. */
  @Test
  void blocksBelowClass() {
    model.createMethod(kunde, Visibility_V001.PUBLIC, "open", "Konto");
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    treeOfCurrentModel();

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "-name : String", "+open() : Konto", "association -> Konto",
      "Konto"), textsInTreeOrder());

    model.createRelation(RelationType_V001.EXTENDS, kunde.id(), konto.id());
    model.createMethod(kunde, Visibility_V001.PUBLIC, "close", "void");
    model.createAttribute(kunde, Visibility_V001.PUBLIC, "age", "int");

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "-name : String", "+age : int", "+open() : Konto",
      "+close() : void", "association -> Konto", "extends -> Konto", "Konto"), textsInTreeOrder());
  }

  /** A class which is taken out and put back has its members again. */
  @Test
  void membersComeBackWithTheirClass() {
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    treeOfCurrentModel();
    model.discardHistory();

    model.remove(kunde);
    assertNull(tree.treeNodeOf(name));
    model.undo();

    assertSame(name, tree.treeNodeOf(name).getUserObject());
  }

  /** A relation stands below the class at its source, after the members, written like in the diagram source. */
  @Test
  void relationBelowItsSourceClass() {
    model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    Relation_LIMO owns = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    owns.fromMultiplicity.set("1");
    owns.toMultiplicity.set("*");
    owns.label.set("owns");
    treeOfCurrentModel();

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "-name : String", "association 1 -> * Konto \"owns\"",
      "Konto"), textsInTreeOrder());
  }

  /** A relation which starts at an attribute stands below the class which has it, and says which attribute. */
  @Test
  void dependencyBelowClassOfItsAttribute() {
    Attribute_LIMO name = model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    model.createRelation(RelationType_V001.DEPENDENCY, name.id(), konto.id());
    treeOfCurrentModel();

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "-name : String", "dependency name -> Konto", "Konto"),
      textsInTreeOrder());
  }

  /** A relation which is drawn, changed and removed follows in the tree, and the new ones keep the order of the model. */
  @Test
  void relationsFollowTheModel() {
    Relation_LIMO first = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    Relation_LIMO second = model.createRelation(RelationType_V001.EXTENDS, kunde.id(), konto.id());
    first.label.set("owns");
    model.removeRelation(second);

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "association -> Konto \"owns\"", "Konto"),
      textsInTreeOrder());
    assertNull(tree.treeNodeOf(second));
  }

  /** A relation whose source is changed moves to the class there. */
  @Test
  void relationMovesWithItsSource() {
    Relation_LIMO relation = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());

    relation.fromId.set(konto.id());
    relation.toId.set(kunde.id());

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "Konto", "association -> Kunde"), textsInTreeOrder());
  }

  /** The text of a relation follows the names of its ends. */
  @Test
  void relationTextFollowsRenamedEnd() {
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());

    konto.name.set("Account");

    assertEquals(List.of("Bank", "Billing", "Core", "Kunde", "association -> Account", "Account"), textsInTreeOrder());
  }

  /** A class which is taken out with its relations and put back by undo has them again. */
  @Test
  void relationsComeBackWithTheirClass() {
    Relation_LIMO relation = model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    treeOfCurrentModel();
    model.discardHistory();

    model.delete(model.scopeOfDeleting(List.of(kunde)), () -> { });
    assertNull(tree.treeNodeOf(relation));
    model.undo();

    assertSame(relation, tree.treeNodeOf(relation).getUserObject());
    assertSame(tree.treeNodeOf(kunde), tree.treeNodeOf(relation).getParent());
  }

  /** The row of the place where a new name is typed never has an empty text: in the look of the application such a row
   * is hardly a pixel high and cuts off the field to type into, which showed at the end of the tree. The field itself
   * starts empty. */
  @Test
  void placeForNameShowsAnIncompressibleText() {
    DefaultMutableTreeNode place = tree.addPending(new PendingNode(core, name -> { }));
    JTree view = new ElementTree(true);
    view.setModel(tree);

    JLabel row = (JLabel) new ElementTreeCellRenderer().getTreeCellRendererComponent(view, place, true, false, true, 1,
      false);

    assertEquals(" ", row.getText());
    assertEquals("", view.convertValueToText(place, true, false, true, 1, false));
  }

  /** A tree which has been disposed doesn't follow the model any more. */
  @Test
  void disposed() {
    tree.dispose();

    model.createPackage(billing, "Archive");

    assertEquals(List.of(), listener.events);
  }

  /** The profile tree shows the stereotypes below its title, and follows additions, renames and removals. */
  @Test
  void profile() {
    Stereotype_LIMO entity = model.createStereotype("Entity");
    ProfileTreeModel profile = new ProfileTreeModel(model, "Profile");
    profile.addTreeModelListener(listener);
    listener.events.clear();

    Stereotype_LIMO service = model.createStereotype("Service");
    entity.name.set("Aggregate");
    model.removeStereotype(service);

    assertEquals(List.of("INSERTED Service in Profile at [1]", "CHANGED Aggregate", "REMOVED Service in Profile at [1]"),
      listener.events);
    assertEquals(1, profile.getChildCount(profile.getRoot()));
  }

  /** Replaces the tree of the set up by one which is made from the model as it is now. */
  private void treeOfCurrentModel() {
    tree.dispose();
    tree = new ModelTreeModel(model);
    tree.addTreeModelListener(listener);
    listener.events.clear();
  }

  private List<String> textsInTreeOrder() {
    List<String> texts = new ArrayList<>();
    collect((DefaultMutableTreeNode) tree.getRoot(), texts);
    return texts;
  }

  private void collect(DefaultMutableTreeNode treeNode, List<String> texts) {
    Object userObject = treeNode.getUserObject();
    texts.add(ElementTreeCellRenderer.textOf(userObject));
    for (int i = 0; i < treeNode.getChildCount(); i++) {
      collect((DefaultMutableTreeNode) treeNode.getChildAt(i), texts);
    }
  }
}

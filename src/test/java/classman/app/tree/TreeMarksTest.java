package classman.app.tree;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The model tree shows every change, also one which lies in a collapsed node or in the content of a diagram. */
class TreeMarksTest {
  private ClassmanModel_LIMO model;
  private ModelTreeModel tree;
  private Package_LIMO domain;
  private Classifier_LIMO account;
  private Diagram_LIMO overview;
  private List<String> contentOfDiagrams = List.of();
  private String activeChangeSet = "yellow";
  private final AtomicInteger repaints = new AtomicInteger();
  private TreeMarks marks;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    domain = model.createPackage(model.root(), "Domain");
    account = model.createClassifier(domain, ClassKind_V001.CLASS, "Account");
    overview = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Overview", "classdiagram {\n}");
    tree = new ModelTreeModel(model);
    marks = new TreeMarks(model, diagram -> contentOfDiagrams, () -> activeChangeSet, repaints::incrementAndGet);
  }

  private DefaultMutableTreeNode nodeOf(Object element) {
    return tree.treeNodeOf((classman.model.live.AbstractElement_LIMO) element);
  }

  /** An element which was added is marked with its change set, a removed one says so for the strike through. */
  @Test
  void elementShowsItsOwnMark() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "pink"));

    TreeMark mark = marks.markOf(nodeOf(account));

    assertEquals("pink", mark.changeSet());
    assertTrue(mark.isRemoval());
    assertNull(marks.markOf(nodeOf(domain)));
  }

  /** A renamed element is marked too, but is not struck through. */
  @Test
  void renamedElementIsMarked() {
    domain.nameChange.set(new TextChangeModel_V001("blue", "Old"));

    assertEquals("blue", marks.markOf(nodeOf(domain)).changeSet());
    assertFalse(marks.markOf(nodeOf(domain)).isRemoval());
  }

  /** A collapsed package hints at the marks below it, and gives the hint up as soon as it is expanded, because the
   * marked rows show themselves. */
  @Test
  void collapsedPackageHintsAtMarksBelow() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "lilac"));

    assertEquals("lilac", marks.hintOf(nodeOf(domain), false));
    assertNull(marks.hintOf(nodeOf(domain), true));
  }

  /** The hint of a node which hides several change sets has the color of the active one. */
  @Test
  void hintPrefersTheActiveChangeSet() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "lilac"));
    model.createClassifier(domain, ClassKind_V001.CLASS, "Loan").change.set(
      new ChangeModel_V001(ChangeType_V001.ADDED, "pink"));

    assertEquals("lilac", marks.hintOf(nodeOf(domain), false));
    activeChangeSet = "pink";
    marks.modelChanged(List.of());
    assertEquals("pink", marks.hintOf(nodeOf(domain), false));
  }

  /** A diagram which isn't marked itself but has marks in its content has the hint, expanded or not, and so has the
   * package which hides it. */
  @Test
  void diagramHintsAtItsContent() {
    contentOfDiagrams = List.of("orange");

    assertEquals("orange", marks.hintOf(nodeOf(overview), true));
    assertEquals("orange", marks.hintOf(nodeOf(model.root()), false));
    assertNull(marks.markOf(nodeOf(overview)));
  }

  /** A tagged value or a stereotype which was added is a mark of its class, though the tree shows neither. */
  @Test
  void tagAndStereotypeMarkTheirClass() {
    account.taggedValues.set(List.of(new TaggedValue_LIMO("T", "x", new ChangeModel_V001(ChangeType_V001.ADDED, "blue"), null, null)));

    assertEquals("blue", marks.markOf(nodeOf(account)).changeSet());
    account.taggedValues.set(List.of());
    account.stereotypeMark.set(new ChangeModel_V001(ChangeType_V001.ADDED, "orange"));
    assertEquals("orange", marks.markOf(nodeOf(account)).changeSet());
  }

  /** A diagram has the hint for a class of the model which is marked and which it shows, though its own source has no
   * mark: the class is in the model, and every diagram which shows it shows it changed. */
  @Test
  void diagramHintsAtMarkedClassItShows() {
    overview.source.set("classdiagram {\n  class Account (" + account.id() + ") at(10, 60)\n}");
    assertNull(marks.hintOf(nodeOf(overview), true));

    account.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "blue"));

    assertEquals("blue", marks.hintOf(nodeOf(overview), true));
    assertEquals("blue", marks.hintOf(nodeOf(model.root()), false));
  }

  /** A mark on a member of a class counts for the diagrams which show the class, and a diagram which doesn't mention the
   * class has no hint. */
  @Test
  void diagramHintsAtMarkedMemberOfItsClass() {
    overview.source.set("classdiagram {\n  class Account (" + account.id() + ") at(10, 60)\n}");
    Diagram_LIMO other = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Other", "classdiagram {\n}");
    classman.model.live.AbstractMember_LIMO balance = model.createAttribute(account,
      classman.model.v001.shared.Visibility_V001.PRIVATE, "balance", "int");

    balance.nameChange.set(new TextChangeModel_V001("orange", "saldo"));

    assertEquals("orange", marks.hintOf(nodeOf(overview), true));
    assertNull(marks.hintOf(nodeOf(other), true));
  }

  /** The tree is painted again when the model changes, because a row can be hinted at by something in another row. */
  @Test
  void repaintsWhenTheModelChanges() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.ADDED, "lilac"));

    assertEquals(1, repaints.get());
  }
}

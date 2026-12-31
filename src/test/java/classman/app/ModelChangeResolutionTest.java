package classman.app;

import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Accepting or rejecting a change set resolves its marks in the model and in the diagrams, and leaves those of other
 * change sets alone. */
class ModelChangeResolutionTest {
  private static final ChangeModel_V001 ADDED = new ChangeModel_V001(ChangeType_V001.ADDED, "yellow");
  private static final ChangeModel_V001 REMOVED = new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow");
  private static final ChangeModel_V001 OTHER = new ChangeModel_V001(ChangeType_V001.ADDED, "pink");

  private ClassmanModel_LIMO model;
  private Classifier_LIMO account;
  private Classifier_LIMO loan;
  private AbstractMember_LIMO balance;
  private Relation_LIMO owns;
  private ModelChangeResolution resolution;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    account = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Account");
    loan = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Loan");
    balance = model.createAttribute(account, Visibility_V001.PRIVATE, "balance", "int");
    owns = model.createRelation(RelationType_V001.ASSOCIATION, account.id(), loan.id());
    model.discardHistory();
    resolution = new ModelChangeResolution(model);
  }

  /** What was added stays and loses its mark, what was removed goes with what depends on it. */
  @Test
  void acceptKeepsAddedAndDropsRemoved() {
    account.change.set(ADDED);
    loan.change.set(REMOVED);

    resolution.resolve("yellow", ChangeResolution_V001.ACCEPT);

    assertNull(account.change.get());
    assertEquals(List.of(account), model.classifiers());
    assertTrue(model.relations().isEmpty());
  }

  /** What was added goes, what was removed stays and loses its mark. */
  @Test
  void rejectDropsAddedAndKeepsRemoved() {
    account.change.set(REMOVED);
    balance.change.set(ADDED);

    resolution.resolve("yellow", ChangeResolution_V001.REJECT);

    assertNull(account.change.get());
    assertTrue(account.members().isEmpty());
    assertEquals(List.of(owns), model.relations());
  }

  /** A text which was changed keeps its new text when accepted and gets the old one back when rejected. */
  @Test
  void textChanges() {
    account.name.set("Konto");
    account.nameChange.set(new TextChangeModel_V001("yellow", "Account"));
    owns.label.set("holds");
    owns.labelChange.set(new TextChangeModel_V001("yellow", "owns"));

    resolution.resolve("yellow", ChangeResolution_V001.REJECT);

    assertEquals("Account", account.name.get());
    assertNull(account.nameChange.get());
    assertEquals("owns", owns.label.get());
    assertNull(owns.labelChange.get());
  }

  /** A tagged value which was added goes when rejected. */
  @Test
  void taggedValues() {
    account.taggedValues.set(List.of(new TaggedValue_LIMO("A", "1", ADDED, null, null),
      new TaggedValue_LIMO("B", "2")));

    resolution.resolve("yellow", ChangeResolution_V001.REJECT);

    assertEquals(List.of(new TaggedValue_LIMO("B", "2")), account.taggedValues.get());
  }

  /** The stereotype which was added goes when rejected. */
  @Test
  void stereotype() {
    account.stereotypeId.set(model.createStereotype("Entity").id());
    account.stereotypeMark.set(ADDED);

    resolution.resolve("yellow", ChangeResolution_V001.REJECT);

    assertNull(account.stereotypeId.get());
    assertNull(account.stereotypeMark.get());
  }

  /** Packages and diagrams are marked like the rest: a removed package goes with all that lies in it, a renamed one is
   * named again when rejected. */
  @Test
  void packagesAndDiagrams() {
    Package_LIMO old = model.createPackage(model.root(), "Old");
    old.change.set(REMOVED);
    Classifier_LIMO inside = model.createClassifier(old, ClassKind_V001.CLASS, "Inside");
    Package_LIMO renamed = model.createPackage(model.root(), "Neu");
    renamed.nameChange.set(new TextChangeModel_V001("yellow", "Alt"));

    resolution.resolve("yellow", ChangeResolution_V001.ACCEPT);

    assertNull(model.find(old.id()));
    assertNull(model.find(inside.id()));
    assertEquals("Neu", renamed.name.get());
    assertNull(renamed.nameChange.get());
  }

  /** The marks of the diagrams go in the same step, and the marks of other change sets stay everywhere. */
  @Test
  void diagramsAndOtherChangeSets() {
    Diagram_LIMO diagram = model.createDiagram(model.root(), CLASS_KIND, "Overview",
      "classdiagram {\n  class A (" + account.id() + ") change(added, yellow) at(10, 60)\n"
        + "  class B (22222222) change(added, pink) at(200, 60)\n}");
    loan.change.set(OTHER);
    account.change.set(ADDED);
    model.discardHistory();

    resolution.resolve("yellow", ChangeResolution_V001.ACCEPT);

    assertFalse(diagram.source.get().contains("change(added, yellow)"), diagram.source.get());
    assertTrue(diagram.source.get().contains("change(added, pink)"), diagram.source.get());
    assertEquals("pink", loan.change.get().changeSet);
    model.undo();
    assertTrue(diagram.source.get().contains("change(added, yellow)"));
    assertEquals("yellow", account.change.get().changeSet);
    assertFalse(model.canUndo());
  }
}

package classman.app;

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

import static classman.diagram.kind.ClassDiagramKind.KIND_CLASS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Merging a change set gives its marks to the other one everywhere in the model and the diagrams, and leaves the marks
 * of the other change sets alone. */
class ModelChangeSetMergeTest {
  private static final ChangeModel_V001 ADDED_YELLOW = new ChangeModel_V001(ChangeType_V001.ADDED, "yellow");
  private static final ChangeModel_V001 REMOVED_YELLOW = new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow");
  private static final ChangeModel_V001 ADDED_LILAC = new ChangeModel_V001(ChangeType_V001.ADDED, "lilac");

  private ClassmanModel_LIMO model;
  private Classifier_LIMO account;
  private Classifier_LIMO loan;
  private AbstractMember_LIMO balance;
  private Relation_LIMO owns;
  private ModelChangeSetMerge merge;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    account = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Account");
    loan = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Loan");
    balance = model.createAttribute(account, Visibility_V001.PRIVATE, "balance", "int");
    owns = model.createRelation(RelationType_V001.ASSOCIATION, account.id(), loan.id());
    model.discardHistory();
    merge = new ModelChangeSetMerge(model);
  }

  private static void assertMark(ChangeType_V001 type, String changeSet, ChangeModel_V001 mark) {
    assertEquals(type, mark.type);
    assertEquals(changeSet, mark.changeSet);
  }

  private static void assertTextMark(String changeSet, String backup, TextChangeModel_V001 mark) {
    assertEquals(changeSet, mark.changeSet);
    assertEquals(backup, mark.backup);
  }

  /** Classes, members and relations get the other change set, and a removed mark stays a removed mark. */
  @Test
  void elementMarks() {
    account.change.set(ADDED_YELLOW);
    loan.change.set(REMOVED_YELLOW);
    balance.change.set(ADDED_YELLOW);
    owns.change.set(ADDED_YELLOW);

    merge.merge("yellow", "pink");

    assertMark(ChangeType_V001.ADDED, "pink", account.change.get());
    assertMark(ChangeType_V001.REMOVED, "pink", loan.change.get());
    assertMark(ChangeType_V001.ADDED, "pink", balance.change.get());
    assertMark(ChangeType_V001.ADDED, "pink", owns.change.get());
  }

  /** A text mark gets the other change set and keeps its backup. */
  @Test
  void textMarksKeepBackup() {
    account.name.set("Konto");
    account.nameChange.set(new TextChangeModel_V001("yellow", "Account"));
    owns.label.set("holds");
    owns.labelChange.set(new TextChangeModel_V001("yellow", "owns"));

    merge.merge("yellow", "pink");

    assertTextMark("pink", "Account", account.nameChange.get());
    assertTextMark("pink", "owns", owns.labelChange.get());
    assertEquals("Konto", account.name.get());
    assertEquals("holds", owns.label.get());
  }

  /** The tagged values and the stereotype of a class are marked like the class. */
  @Test
  void taggedValuesAndStereotype() {
    account.taggedValues.set(List.of(new TaggedValue_LIMO("A", "1", ADDED_YELLOW, null, null)));
    account.stereotypeId.set(model.createStereotype("Entity").id());
    account.stereotypeMark.set(ADDED_YELLOW);

    merge.merge("yellow", "pink");

    assertEquals(1, account.taggedValues.get().size());
    assertMark(ChangeType_V001.ADDED, "pink", account.taggedValues.get().get(0).change());
    assertMark(ChangeType_V001.ADDED, "pink", account.stereotypeMark.get());
  }

  /** Packages, their names and the sources of the diagrams are in the merge as well. */
  @Test
  void packagesAndDiagrams() {
    Package_LIMO core = model.createPackage(model.root(), "Core");
    core.change.set(ADDED_YELLOW);
    Package_LIMO renamed = model.createPackage(core, "Neu");
    renamed.nameChange.set(new TextChangeModel_V001("yellow", "Alt"));
    Diagram_LIMO diagram = model.createDiagram(model.root(), KIND_CLASS, "Overview",
      "classdiagram {\n  class A (" + account.id() + ") change(added, yellow) at(10, 60)\n}");

    merge.merge("yellow", "pink");

    assertMark(ChangeType_V001.ADDED, "pink", core.change.get());
    assertTextMark("pink", "Alt", renamed.nameChange.get());
    assertTrue(diagram.source.get().contains("change(added, pink)"), diagram.source.get());
    assertFalse(diagram.source.get().contains("yellow"), diagram.source.get());
  }

  /** The marks of a third change set stay, and the whole merge is one step for undo. */
  @Test
  void otherSetsAndUndo() {
    account.change.set(ADDED_YELLOW);
    loan.change.set(ADDED_LILAC);
    model.discardHistory();

    merge.merge("yellow", "pink");

    assertMark(ChangeType_V001.ADDED, "lilac", loan.change.get());
    model.undo();
    assertMark(ChangeType_V001.ADDED, "yellow", account.change.get());
    assertFalse(model.canUndo());
  }

  /** Merging a change set into itself does nothing, not even a step for undo. */
  @Test
  void sameSetNoStep() {
    account.change.set(ADDED_YELLOW);
    model.discardHistory();

    merge.merge("yellow", "yellow");

    assertMark(ChangeType_V001.ADDED, "yellow", account.change.get());
    assertFalse(model.canUndo());
  }
}

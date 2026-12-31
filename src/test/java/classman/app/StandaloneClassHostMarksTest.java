package classman.app;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the editor marks with a change set belongs to the model, like what it changes: the marks are kept there, so that
 * the explorer shows them and every diagram of the element shows them again when it is opened anew. */
class StandaloneClassHostMarksTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private ClassmanModel_LIMO model;
  private Classifier_LIMO account;
  private StandaloneClassHost host;
  private Diagram_LIMO diagram;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("7b2f90c1", "Entity");
    account = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createAttribute(account, "0a0a0a01", Visibility_V001.PRIVATE, "x", "String");
    diagram = model.createDiagram(model.root(), CLASS_KIND, "Overview",
      "classdiagram {\n  class A (11111111) at(10, 60)\n}");
    host = new StandaloneClassHost(model, diagram,
      new StereotypeTranslation(new ProfileStereotypes(model), new StereotypeReferences_V001()));
  }

  /** A new name which the editor has marked is the marked name of the class in the model, and the diagram shows it. */
  @Test
  void renamedClass() {
    host.sourceChanged("classdiagram {\n  class B was(yellow, A) (11111111) at(10, 60)\n}");

    assertEquals("yellow", account.nameChange.get().changeSet);
    assertEquals("A", account.nameChange.get().backup);
    assertTrue(host.source().contains("was(yellow, A)"), host.source());
  }

  /** A stereotype which the editor has marked as added keeps its mark. */
  @Test
  void addedStereotype() {
    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60) <<Entity>> (7b2f90c1) change(added, yellow)\n}");

    assertEquals("yellow", account.stereotypeMark.get().changeSet);
    assertTrue(host.source().contains("change(added, yellow)"), host.source());
  }

  /** A tagged value which the editor has added keeps its mark. */
  @Test
  void addedTag() {
    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60) {T=x change(added, yellow)}\n}");

    assertEquals("yellow", account.taggedValues.get().get(0).change().changeSet);
  }

  /** The mark on the name of a member which exists goes to the member. */
  @Test
  void renamedAttribute() {
    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60) {\n    -y was(yellow, x) (0a0a0a01) : String\n  }\n}");

    assertEquals("yellow", account.members().get(0).nameChange.get().changeSet);
    assertTrue(host.source().contains("was(yellow, x)"), host.source());
  }

  /** A class which the editor has created and marked as added is added in the model. */
  @Test
  void createdClass() {
    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60)\n"
      + "  class B (22222222) change(added, yellow) at(200, 60)\n}");

    Classifier_LIMO created = model.find("22222222", Classifier_LIMO.class);
    assertNotNull(created);
    assertEquals("yellow", created.change.get().changeSet);
    assertNull(account.change.get());
  }

  /** A mark which the model has on a class shows in every diagram which places it, without the diagram storing it. */
  @Test
  void removedClassShowsInDiagram() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    assertTrue(host.source().contains("change(removed, yellow)"), host.source());
    assertFalse(diagram.source.get().contains("change("), diagram.source.get());
  }

  /** What the editor reports back of a mark of the model is not stored in the diagram, so that taking the mark back in
   * the model (undo) takes it out of the diagram too. */
  @Test
  void markOfModelIsNotStoredBack() {
    account.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    host.sourceChanged(host.source());
    account.change.set(null);

    assertFalse(diagram.source.get().contains("change("), diagram.source.get());
    assertFalse(host.source().contains("change("), host.source());
  }

  /** A class which the editor creates is added in the model, and the diagram shows that from the model. */
  @Test
  void createdClassIsNotStoredWithItsMark() {
    host.sourceChanged("classdiagram {\n  class A (11111111) at(10, 60)\n"
      + "  class B (22222222) change(added, yellow) at(200, 60)\n}");

    assertFalse(diagram.source.get().contains("change("), diagram.source.get());
    assertTrue(host.source().contains("change(added, yellow)"), host.source());
  }

  /** A mark which only the diagram has, because the class was put into it while changes were tracked, stays there. */
  @Test
  void markOfDiagramStays() {
    host.sourceChanged("classdiagram {\n  class A (11111111) change(added, yellow) at(10, 60)\n}");

    assertNull(account.change.get());
    assertTrue(diagram.source.get().contains("change(added, yellow)"), diagram.source.get());
  }

  /** A relation which the model has marked as removed shows so in the diagram. */
  @Test
  void removedRelationShowsInDiagram() {
    Classifier_LIMO other = model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "B");
    Relation_LIMO owns = model.createRelation("e0000009", RelationType_V001.ASSOCIATION, account.id(), other.id());
    diagram.source.set("classdiagram {\n  class A (11111111) at(10, 60)\n  class B (22222222) at(200, 60)\n"
      + "  association (e0000009) 11111111 -> 22222222\n}");
    owns.change.set(new ChangeModel_V001(ChangeType_V001.REMOVED, "yellow"));

    assertTrue(host.source().contains("change(removed, yellow)"), host.source());
    host.sourceChanged(host.source());
    owns.change.set(null);
    assertFalse(host.source().contains("change("), host.source());
  }
}

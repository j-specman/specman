package classman.app;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    model.createStereotype("7b2f90c1", "Entity");
    account = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    model.createAttribute(account, "0a0a0a01", Visibility_V001.PRIVATE, "x", "String");
    Diagram_LIMO diagram = model.createDiagram(model.root(), "classdiagram", "Overview",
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

    Classifier_LIMO created = (Classifier_LIMO) model.find("22222222");
    assertNotNull(created);
    assertEquals("yellow", created.change.get().changeSet);
    assertNull(account.change.get());
  }
}

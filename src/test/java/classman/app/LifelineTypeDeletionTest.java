package classman.app;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deleting a class which is the type of lifelines: the user is told which, and the lifelines lose their type. */
class LifelineTypeDeletionTest {
  private static final String FLOW = """
      sequencediagram "Flow" (bbbbbbbb) {
          lifeline alice (11111111) : "Old name" type(33333333)
          lifeline shop (22222222) : Shop type(44444444)
          lifeline x (55555555) : Free
      }""";

  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Diagram_LIMO flow;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(5));
    Package_LIMO core = model.createPackage(model.root(), "Core");
    customer = model.createClassifier(core, "33333333", ClassKind_V001.CLASS, "Customer");
    model.createClassifier(core, "44444444", ClassKind_V001.CLASS, "Shop");
    flow = model.createDiagram(model.root(), "bbbbbbbb", SEQUENCE_KIND, "Flow", FLOW);
  }

  /** The warning lists the lifelines of the class, each with its diagram. */
  @Test
  void warningListsLifelines() {
    DeletionWarning warning = new ModelDeletion(model, customer).warning();

    assertNotNull(warning);
    assertEquals(List.of("Flow: alice"), warning.groups().get(0).shownLines());
  }

  /** The lifeline has no type any more, neither a reference nor a text, the others stay as they are. */
  @Test
  void lifelineLosesItsType() {
    new ModelDeletion(model, customer).perform();

    assertTrue(flow.source.get().contains("lifeline alice (11111111)"), flow.source.get());
    assertFalse(flow.source.get().contains("alice (11111111) :"), flow.source.get());
    assertFalse(flow.source.get().contains("Old name"), flow.source.get());
    assertFalse(flow.source.get().contains("33333333"), flow.source.get());
    assertTrue(flow.source.get().contains("type(44444444)"), flow.source.get());
  }

  /** Undo takes back the class and the reference in one step. */
  @Test
  void undoRestoresReference() {
    new ModelDeletion(model, customer).perform();

    model.undo();

    assertNotNull(model.find("33333333"));
    assertEquals(FLOW, flow.source.get());
  }

  /** A class which no lifeline has as type needs no warning and leaves the diagram alone. */
  @Test
  void unrelatedClassLeavesDiagram() {
    Classifier_LIMO fresh = model.createClassifier(model.root(), ClassKind_V001.CLASS, "Fresh");

    assertNull(new ModelDeletion(model, fresh).warning());
    new ModelDeletion(model, fresh).perform();

    assertEquals(FLOW, flow.source.get());
  }
}

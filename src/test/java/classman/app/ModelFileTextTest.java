package classman.app;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static classman.diagram.kind.ClassDiagramKind.KIND_CLASS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A model file explains its class diagrams: they say what the model says about their classes, as it is now. */
class ModelFileTextTest {
  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Diagram_LIMO diagram;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(5));
    customer = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "Customer");
    model.createAttribute(customer, "0a0a0a01", Visibility_V001.PRIVATE, "name", "String");
    diagram = model.createDiagram(model.root(), "aaaaaaaa", KIND_CLASS, "Overview",
      "classdiagram \"Overview\" (aaaaaaaa) {\n  class Customer (11111111) at(10, 60)\n}");
  }

  /** The diagram in the file has the current name and members, the stored text of the diagram doesn't change. */
  @Test
  void diagramInFileShowsTheModel() {
    customer.name.set("Client");

    String file = ModelFileText.of(model);

    assertTrue(file.contains("class Client (11111111)"), file);
    assertTrue(file.contains("-name (0a0a0a01) : String"), file);
    assertFalse(diagram.source.get().contains("Client"));
  }

  /** Reading such a file and writing it again changes nothing. */
  @Test
  void writtenFileIsStable() throws Exception {
    String file = ModelFileText.of(model);

    ClassmanModel_LIMO reloaded = LiveModelLoader.loadText(file);

    assertEquals(file, ModelFileText.of(reloaded));
  }
}

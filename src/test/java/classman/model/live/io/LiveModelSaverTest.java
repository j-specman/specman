package classman.model.live.io;

import classman.VersionInHeader;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A live model is saved in the canonical form: a loaded file comes out as it was, and a model built in the memory comes
 * back from its text as the same model. */
class LiveModelSaverTest {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  /** The sample file is loaded and saved again without a change, which gives the same text. */
  @Test
  void sampleRoundTrip() throws Exception {
    String sample = Files.readString(SAMPLE);

    assertEquals(sample, VersionInHeader.pinned(LiveModelSaver.saveText(LiveModelLoader.loadText(sample))));
  }

  /** A package which is folded in the file is folded in the model, and is saved as folded. */
  @Test
  void collapsedPackageRoundTrip() throws Exception {
    String text = Files.readString(SAMPLE).replace("package Core (22220000) in 11110000",
      "package Core (22220000) in 11110000 collapsed");

    ClassmanModel_LIMO model = LiveModelLoader.loadText(text);

    assertTrue(model.find("22220000", Package_LIMO.class).isCollapsed());
    assertFalse(model.find("11110000", Package_LIMO.class).isCollapsed());
    assertEquals(text, VersionInHeader.pinned(LiveModelSaver.saveText(model)));
  }

  /** A model which was built by the user's steps, with an undo among them, is saved and loaded to the same text. */
  @Test
  void builtModelRoundTrip() throws Exception {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Shop", new Random(5));
    Stereotype_LIMO entity = model.createStereotype("Entity");
    entity.icon.set("<svg width=\"16\"><g id=\"a`b\"/></svg>");
    Package_LIMO core = model.createPackage(model.root(), "Core");
    Classifier_LIMO order = model.createClassifier(core, ClassKind_V001.CLASS, "Order");
    Classifier_LIMO item = model.createClassifier(model.root(), ClassKind_V001.INTERFACE, "Item");
    order.stereotypeId.set(entity.id());
    model.createAttribute(order, Visibility_V001.PRIVATE, "number", "String");
    model.createMethod(item, Visibility_V001.PUBLIC, "price", "int");
    Relation_LIMO relation = model.createRelation(RelationType_V001.IMPLEMENTS, order.id(), item.id());
    model.createPackage(core, "Scrap");
    model.undo();

    String text = LiveModelSaver.saveText(model);

    assertTrue(text.contains("package Core (" + core.id() + ")\n"));
    assertTrue(text.contains("class Order (" + order.id() + ") in " + core.id() + " <<Entity>> (" + entity.id() + ")"));
    assertTrue(text.contains("implements (" + relation.id() + ") " + order.id() + " -> " + item.id()));
    assertFalse(text.contains("Scrap"));
    assertTrue(text.contains(" icon `<svg width=\"16\"><g id=\"a&#96;b\"/></svg>`"), text);
    assertEquals(text, LiveModelSaver.saveText(LiveModelLoader.loadText(text)));
  }
}

package classman.diagram.common.profile;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A file names the stereotype of the profile by its ID, the editor and the renderer by its name, for every form of
 * diagram which has stereotypes. */
class StereotypeTranslationTest {
  private static final String CLASS_FILE = "classdiagram {\n  class A (11111111) at(10, 10) <<Entity>> (7b2f90c1)\n}";
  private static final String SEQUENCE_FILE = "sequencediagram {\n  lifeline A (11111111) at(100) <<Entity>> (7b2f90c1)\n}";

  private Stereotype_LIMO entity;
  private ProfileStereotypes profile;

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(1));
    entity = model.createStereotype("7b2f90c1", "Entity");
    profile = new ProfileStereotypes(model);
  }

  /** In a class diagram the editor gets a reference by name, and the file gets the ID back. */
  @Test
  void classDiagram() {
    StereotypeTranslation translation = new StereotypeTranslation(profile, new StereotypeReferences_V001());

    String editor = translation.toEditor(CLASS_FILE);

    assertTrue(editor.contains("<<:Entity>>"), editor);
    assertFalse(editor.contains("7b2f90c1"), editor);
    assertTrue(translation.fromEditor(editor).contains("<<Entity>> (7b2f90c1)"));
  }

  /** The same for the lifelines of a sequence diagram. */
  @Test
  void sequenceDiagram() {
    StereotypeTranslation translation = new StereotypeTranslation(profile, new SequenceStereotypeReferences_V001());

    String editor = translation.toEditor(SEQUENCE_FILE);

    assertTrue(editor.contains("<<:Entity>>"), editor);
    assertFalse(editor.contains("7b2f90c1"), editor);
    assertTrue(translation.fromEditor(editor).contains("<<Entity>> (7b2f90c1)"));
  }

  /** A stereotype which is renamed in the profile is shown with its new name, the file keeps the ID. */
  @Test
  void renamedStereotype() {
    StereotypeTranslation translation = new StereotypeTranslation(profile, new StereotypeReferences_V001());
    entity.name.set("Domain");

    String editor = translation.toEditor(CLASS_FILE);

    assertTrue(editor.contains("<<:Domain>>"), editor);
    assertTrue(translation.fromEditor(editor).contains("<<Domain>> (7b2f90c1)"));
  }

  /** What the profile doesn't know stays as it is, so nothing is lost. */
  @Test
  void unknownStereotypeStays() {
    StereotypeTranslation translation = new StereotypeTranslation(profile, new StereotypeReferences_V001());
    String file = "classdiagram {\n  class A (11111111) at(10, 10) <<Ghost>> (99999999)\n  class B (22222222) at(10, 80) <<Free text>>\n}";
    String ghostReference = "classdiagram {\n  class A (11111111) at(10, 10) <<:Ghost>>\n}";

    assertEquals(file, translation.toEditor(file));
    assertEquals(ghostReference, translation.fromEditor(ghostReference));
  }
}

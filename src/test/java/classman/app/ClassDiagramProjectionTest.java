package classman.app;

import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the editor shows of a class diagram comes from the model, and what the diagram stores is only its own. */
class ClassDiagramProjectionTest {
  private static final String PLACED = "classdiagram {\n  class Customer (11111111) at(10, 60)\n}";

  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Attribute_LIMO name;
  private ClassDiagramProjection projection;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(5));
    customer = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "Customer");
    name = model.createAttribute(customer, "0a0a0a01", Visibility_V001.PRIVATE, "name", "String");
    projection = new ClassDiagramProjection(model);
  }

  /** A class without member lines shows the members of the model. */
  @Test
  void membersOfModelShow() {
    String shown = projection.project(PLACED);

    assertTrue(shown.contains("-name (0a0a0a01) : String"), shown);
  }

  /** The stored text isn't touched when the model changes: the diagram shows the new name by itself. */
  @Test
  void renamedClassShows() {
    customer.name.set("Client");

    assertTrue(projection.project(PLACED).contains("class Client (11111111)"));
  }

  /** A member which the model gets later shows in the diagram without anybody putting it there. */
  @Test
  void newMemberShows() {
    model.createAttribute(customer, "0a0a0a02", Visibility_V001.PUBLIC, "age", "int");

    String shown = projection.project(PLACED);

    assertTrue(shown.contains("-name (0a0a0a01) : String"), shown);
    assertTrue(shown.contains("+age (0a0a0a02) : int"), shown);
  }

  /** The members which the diagram hides stay hidden when the model changes. */
  @Test
  void hiddenMemberStaysHidden() {
    String hiding = "classdiagram {\n  class Customer (11111111) at(10, 60) {\n    -name (0a0a0a01) : String (hidden)\n  }\n}";
    model.createAttribute(customer, "0a0a0a02", Visibility_V001.PUBLIC, "age", "int");

    String shown = projection.project(hiding);

    assertTrue(shown.contains("(hidden)"), shown);
    assertEquals(1, shown.split("\\(hidden\\)", -1).length - 1, shown);
    assertTrue(shown.indexOf("age") > 0 && !shown.substring(shown.indexOf("age")).contains("(hidden)"), shown);
  }

  /** The look of the model counts unless the diagram has its own, part by part. */
  @Test
  void modelStyleCountsUnlessOverridden() {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#e0ffe0";
    style.textColor = "#112233";
    customer.style.set(style);
    String overriding = "classdiagram {\n  class Customer (11111111) at(10, 60) style(fill=\"#ff0000\")\n}";

    String shown = projection.project(overriding);

    assertTrue(shown.contains("fill=\"#ff0000\""), shown);
    assertTrue(shown.contains("textcolor=\"#112233\""), shown);
    assertFalse(shown.contains("#e0ffe0"), shown);
  }

  /** What the editor reports is stored without what the model says already. */
  @Test
  void storedTextKeepsOnlyWhatIsTheDiagrams() {
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#e0ffe0";
    customer.style.set(style);
    model.createAttribute(customer, "0a0a0a02", Visibility_V001.PUBLIC, "age", "int");
    String editorText = projection.project(PLACED).replace("-name (0a0a0a01) : String", "-name (0a0a0a01) : String (hidden)");

    String stored = projection.stored(editorText);

    assertFalse(stored.contains("e0ffe0"), stored);
    assertFalse(stored.contains("age"), stored);
    assertTrue(stored.contains("(hidden)"), stored);
    assertEquals(editorText, projection.project(stored));
  }

  /** What the editor reports without any change of the model is the same after it has been stored and shown again. */
  @Test
  void shownTextIsStable() {
    String shown = projection.project(PLACED);

    assertEquals(shown, projection.project(projection.stored(shown)));
  }

  /** A class which the model doesn't have, because the editor has just created it, stays as it is. */
  @Test
  void classUnknownToModelStays() {
    String fresh = "classdiagram {\n  class Fresh (22222222) at(10, 60) {\n    +x (0a0a0a09) : int\n  }\n}";

    assertEquals(fresh, projection.project(fresh));
    assertEquals(fresh, projection.stored(fresh));
  }

  /** A class of the diagram which has another kind in the model is not changed into that kind. */
  @Test
  void classOfOtherKindStays() {
    String asInterface = "classdiagram {\n  interface Customer (11111111) at(10, 60)\n}";

    assertEquals(asInterface, projection.project(asInterface));
  }

  /** A source which can't be read is given back as it is: the editor reports the problem. */
  @Test
  void brokenSourceStays() {
    assertEquals("classdiagram {", projection.project("classdiagram {"));
  }

  @Test
  void renamedMemberShows() {
    name.name.set("fullName");

    assertTrue(projection.project(PLACED).contains("-fullName (0a0a0a01) : String"));
  }
}

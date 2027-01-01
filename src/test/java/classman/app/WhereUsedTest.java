package classman.app;

import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.model.v001.builder.RelationBuilder.association;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The diagrams in which an element of the model appears. */
class WhereUsedTest {
  private static final String CORE_ID = "c0c0c0c0";
  private static final String CUSTOMER_ID = "11111111";
  private static final String ORDER_ID = "22222222";
  private static final String PLACED_ID = "33333333";
  private static final String NAME_ID = "0a0a0a01";
  private static final String AGE_ID = "0a0a0a02";
  private static final String RENAME_ID = "0b0b0b01";
  private static final String ENTITY_ID = "7b2f90c1";
  private static final String UNUSED_ID = "7b2f90c2";
  private static final String OVERVIEW_ID = "dddddd01";
  private static final String BILLING_ID = "dddddd02";
  private static final String ORDERS_ONLY_ID = "dddddd03";
  private static final String PROCESS_ID = "dddddd04";

  private static final String OVERVIEW = """
      classdiagram {
        class Customer (%1$s) at(10, 10)
        class Order (%2$s) at(200, 10)
        association (%3$s) %1$s -- %2$s
      }""".formatted(CUSTOMER_ID, ORDER_ID, PLACED_ID);
  private static final String BILLING = """
      classdiagram {
        class Customer (%s) at(10, 10) {
          -name (%s) : String
          -age (%s) : int (hidden)
        }
      }""".formatted(CUSTOMER_ID, NAME_ID, AGE_ID);
  private static final String ORDERS_ONLY = "classdiagram {\n  class Order (" + ORDER_ID + ") at(10, 10)\n}";
  private static final String PROCESS = """
      sequencediagram {
        lifeline A (aaaaaaaa) at(40) : A type(%s)
      }""".formatted(CUSTOMER_ID);
  private static final String SKETCH = "sketchdiagram {\n}";

  private ClassmanModel_LIMO model;
  private Package_LIMO core;
  private Classifier_LIMO customer;
  private Classifier_LIMO order;
  private Relation_LIMO placed;
  private Diagram_LIMO overview;
  private Diagram_LIMO billing;
  private Diagram_LIMO ordersOnly;
  private Diagram_LIMO process;
  private WhereUsed whereUsed;

  @BeforeEach
  void setUp() throws Exception {
    model = new ClassmanModelBuilder().name("Shop")
      .add(new PackageBuilder("Core", CORE_ID)
        .add(new ClassBuilder("Customer", CUSTOMER_ID))
        .add(new ClassBuilder("Order", ORDER_ID)))
      .add(association("Customer", "Order").id(PLACED_ID))
      .diagram(new DiagramBuilder(CLASS_KIND, OVERVIEW).id(OVERVIEW_ID))
      .diagram(new DiagramBuilder(CLASS_KIND, BILLING).id(BILLING_ID))
      .diagram(new DiagramBuilder(CLASS_KIND, ORDERS_ONLY).id(ORDERS_ONLY_ID))
      .diagram(new DiagramBuilder(SEQUENCE_KIND, PROCESS).id(PROCESS_ID))
      .diagram(new DiagramBuilder(SKETCH_KIND, SKETCH))
      .buildLiveModel();
    core = model.find(CORE_ID, Package_LIMO.class);
    customer = model.find(CUSTOMER_ID, Classifier_LIMO.class);
    order = model.find(ORDER_ID, Classifier_LIMO.class);
    placed = model.find(PLACED_ID, Relation_LIMO.class);
    overview = model.find(OVERVIEW_ID, Diagram_LIMO.class);
    billing = model.find(BILLING_ID, Diagram_LIMO.class);
    ordersOnly = model.find(ORDERS_ONLY_ID, Diagram_LIMO.class);
    process = model.find(PROCESS_ID, Diagram_LIMO.class);
    whereUsed = new WhereUsed(model);
  }

  /** A class is in the class diagrams which place it and in the sequence diagrams with a lifeline of its type. */
  @Test
  void classInClassAndSequenceDiagrams() {
    assertEquals(List.of(overview, billing, process), whereUsed.diagramsOf(customer));
    assertEquals(List.of(overview, ordersOnly), whereUsed.diagramsOf(order));
  }

  /** A relation is only in the class diagrams which place it. */
  @Test
  void relationInClassDiagrams() {
    assertEquals(List.of(overview), whereUsed.diagramsOf(placed));
  }

  /** A member is in the diagrams which place its class, unless they hide it. */
  @Test
  void memberInDiagramsWhichShowIt() {
    Attribute_LIMO name = model.createAttribute(customer, NAME_ID, Visibility_V001.PRIVATE, "name", "String");
    Attribute_LIMO age = model.createAttribute(customer, AGE_ID, Visibility_V001.PRIVATE, "age", "int");
    Method_LIMO rename = model.createMethod(customer, RENAME_ID, Visibility_V001.PUBLIC, "rename", "void");

    assertEquals(List.of(overview, billing), whereUsed.diagramsOf(name));
    assertEquals(List.of(overview), whereUsed.diagramsOf(age));
    assertEquals(List.of(overview, billing), whereUsed.diagramsOf(rename));
  }

  /** A member of a compartment which a diagram hides as a whole is not used there, however it is set for the single
   * members. */
  @Test
  void memberOfHiddenCompartmentNotUsed() {
    Attribute_LIMO name = model.createAttribute(customer, NAME_ID, Visibility_V001.PRIVATE, "name", "String");
    Method_LIMO rename = model.createMethod(customer, RENAME_ID, Visibility_V001.PUBLIC, "rename", "void");
    Diagram_LIMO noMethods = model.createDiagram(model.root(), "dddddd07", CLASS_KIND, "No methods",
      "classdiagram {\n  class Customer (" + CUSTOMER_ID + ") at(10, 10) hidemethods\n}");
    Diagram_LIMO noAttributes = model.createDiagram(model.root(), "dddddd08", CLASS_KIND, "No attributes",
      "classdiagram {\n  class Customer (" + CUSTOMER_ID + ") at(10, 10) hideattributes\n}");

    assertEquals(List.of(overview, billing, noMethods), whereUsed.diagramsOf(name));
    assertEquals(List.of(overview, billing, noAttributes), whereUsed.diagramsOf(rename));
  }

  /** A stereotype is in the class diagrams which place a class with it, and in the sequence diagrams which have a
   * lifeline with it. */
  @Test
  void stereotypeInDiagramsWithItsUsers() {
    Stereotype_LIMO entity = model.createStereotype(ENTITY_ID, "Entity");
    Stereotype_LIMO unused = model.createStereotype(UNUSED_ID, "Unused");
    order.stereotypeId.set(entity.id());
    Diagram_LIMO flow = model.createDiagram(model.root(), "dddddd06", SEQUENCE_KIND, "Flow",
      "sequencediagram {\n  lifeline B (bbbbbbbb) at(40) <<Entity>> (" + ENTITY_ID + ")\n}");

    assertEquals(List.of(overview, ordersOnly, flow), whereUsed.diagramsOf(entity));
    assertEquals(List.of(), whereUsed.diagramsOf(unused));
  }

  /** A stereotype is in a sketch diagram with an icon which shows it, by its ID or, as after it was created again, by its
   * name only. */
  @Test
  void stereotypeInSketchDiagramsWithItsIcons() {
    Stereotype_LIMO entity = model.createStereotype(ENTITY_ID, "Entity");
    Stereotype_LIMO unused = model.createStereotype(UNUSED_ID, "Unused");
    Diagram_LIMO byId = model.createDiagram(model.root(), "dddddd07", SKETCH_KIND, "ById",
      "sketchdiagram {\n  icon (1c0c0c01) at(5, 6) size(24, 24) \"Old\" (" + ENTITY_ID + ")\n}");
    Diagram_LIMO byName = model.createDiagram(model.root(), "dddddd08", SKETCH_KIND, "ByName",
      "sketchdiagram {\n  icon (1c0c0c02) at(5, 6) size(24, 24) \"Entity\"\n}");
    model.createDiagram(model.root(), "dddddd09", SKETCH_KIND, "Other",
      "sketchdiagram {\n  icon (1c0c0c03) at(5, 6) size(24, 24) \"Ghost\"\n}");

    assertEquals(List.of(byId, byName), whereUsed.diagramsOf(entity));
    assertEquals(List.of(), whereUsed.diagramsOf(unused));
  }

  /** The classes of a class diagram which have a stereotype are those the diagram places, not all of the model. */
  @Test
  void classesWithStereotypeInDiagram() {
    Stereotype_LIMO entity = model.createStereotype(ENTITY_ID, "Entity");
    customer.stereotypeId.set(entity.id());
    order.stereotypeId.set(entity.id());

    assertEquals(List.of(customer.id()), whereUsed.classesWith(entity, BILLING).stream().map(Classifier_LIMO::id).toList());
  }

  /** A package and a diagram are in no diagram. */
  @Test
  void packageAndDiagramInNoDiagram() {
    assertEquals(List.of(), whereUsed.diagramsOf(core));
    assertEquals(List.of(), whereUsed.diagramsOf(overview));
  }

  /** A diagram is in the diagrams of every kind which have a link to it. */
  @Test
  void diagramInDiagramsWithALinkToIt() {
    String toOverview = "\"classman://#" + OVERVIEW_ID + ",Overview\"";
    Diagram_LIMO classLinks = model.createDiagram(model.root(), "dddddd06", CLASS_KIND, "Class links",
      "classdiagram {\n  link (c1c1c1c1) at(10, 10) <<classdiagram>> " + toOverview + "\n}");
    Diagram_LIMO sequenceLinks = model.createDiagram(model.root(), "dddddd07", SEQUENCE_KIND, "Sequence links",
      "sequencediagram {\n  link (c2c2c2c2) at(10, 10) <<classdiagram>> " + toOverview + "\n}");
    Diagram_LIMO sketchLinks = model.createDiagram(model.root(), "dddddd08", SKETCH_KIND, "Sketch links",
      "sketchdiagram {\n  link (c3c3c3c3) at(10, 10) <<classdiagram>> " + toOverview + "\n}");
    model.createDiagram(model.root(), "dddddd09", CLASS_KIND, "Other link",
      "classdiagram {\n  link (c4c4c4c4) at(10, 10) <<classdiagram>> \"classman://#" + BILLING_ID + ",Billing\"\n}");

    assertEquals(List.of(classLinks, sequenceLinks, sketchLinks), whereUsed.diagramsOf(overview));
  }

  /** A class which no diagram shows is in none. */
  @Test
  void unplacedClassInNoDiagram() {
    Classifier_LIMO fresh = model.createClassifier(core, ClassKind_V001.CLASS, "Fresh");

    assertEquals(List.of(), whereUsed.diagramsOf(fresh));
  }

  /** A source which can't be read is no place of anything. */
  @Test
  void unreadableSourceIsNoPlace() {
    process.source.set("this is no diagram");
    billing.source.set("this is no diagram");

    assertEquals(List.of(overview), whereUsed.diagramsOf(customer));
  }
}

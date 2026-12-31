package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.Attribute_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.model.v001.builder.RelationBuilder.association;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What deleting a node takes along in the model and in the stored texts of the diagrams, and what the user is told. */
class ModelDeletionTest {
  private static final String CORE_ID = "c0c0c0c0";
  private static final String CUSTOMER_ID = "11111111";
  private static final String ORDER_ID = "22222222";
  private static final String PLACED_ID = "33333333";
  private static final String OVERVIEW_ID = "dddddd01";
  private static final String BILLING_ID = "dddddd02";
  private static final String ORDERS_ONLY_ID = "dddddd03";

  private static final String OVERVIEW = """
      classdiagram {
        class Customer (%1$s) at(10, 10)
        class Order (%2$s) at(200, 10)
        association (%3$s) %1$s -- %2$s
        note (a0000001) "about customers"
        anchor (f0000001) a0000001 -- %1$s
      }""".formatted(CUSTOMER_ID, ORDER_ID, PLACED_ID);
  private static final String BILLING = "classdiagram {\n  class Customer (" + CUSTOMER_ID + ") at(10, 10)\n}";
  private static final String ORDERS_ONLY = "classdiagram {\n  class Order (" + ORDER_ID + ") at(10, 10)\n}";

  private ClassmanModel_LIMO model;
  private Package_LIMO core;
  private Classifier_LIMO customer;
  private Classifier_LIMO order;
  private Relation_LIMO placed;
  private Diagram_LIMO overview;
  private Diagram_LIMO billing;
  private Diagram_LIMO ordersOnly;

  @BeforeEach
  void setUp() throws Exception {
    model = new ClassmanModelBuilder().name("Shop")
      .add(new PackageBuilder("Core", CORE_ID)
        .add(new ClassBuilder("Customer", CUSTOMER_ID))
        .add(new ClassBuilder("Order", ORDER_ID)))
      .add(association("Customer", "Order").id(PLACED_ID).from("1").to("*"))
      .diagram(new DiagramBuilder(ClassDiagramKind.KEYWORD, "Overview", OVERVIEW).id(OVERVIEW_ID))
      .diagram(new DiagramBuilder(ClassDiagramKind.KEYWORD, "Billing", BILLING).id(BILLING_ID))
      .diagram(new DiagramBuilder(ClassDiagramKind.KEYWORD, "Orders", ORDERS_ONLY).id(ORDERS_ONLY_ID))
      .buildLiveModel();
    core = model.find(CORE_ID, Package_LIMO.class);
    customer = model.find(CUSTOMER_ID, Classifier_LIMO.class);
    order = model.find(ORDER_ID, Classifier_LIMO.class);
    placed = model.find(PLACED_ID, Relation_LIMO.class);
    overview = model.find(OVERVIEW_ID, Diagram_LIMO.class);
    billing = model.find(BILLING_ID, Diagram_LIMO.class);
    ordersOnly = model.find(ORDERS_ONLY_ID, Diagram_LIMO.class);
  }

  /** A class without relations which no diagram shows goes without a question. */
  @Test
  void freshClassNeedsNoWarning() {
    Classifier_LIMO fresh = model.createClassifier(core, ClassKind_V001.CLASS, "Fresh");

    assertNull(new ModelDeletion(model, fresh).warning());
  }

  /** The warning lists the relations, with their multiplicities, and the diagrams which show the class. */
  @Test
  void warningListsRelationsAndPlacements() {
    DeletionWarning warning = new ModelDeletion(model, customer).warning();

    assertEquals("Delete class \"Customer\"?", warning.question());
    assertEquals(2, warning.groups().size());
    assertEquals("Relations (1)", warning.groups().get(0).heading());
    assertEquals(List.of("Customer 1 -- * Order (association)"), warning.groups().get(0).shownLines());
    assertEquals("Placements in diagrams (2)", warning.groups().get(1).heading());
    assertEquals(List.of("Overview", "Billing"), warning.groups().get(1).shownLines());
  }

  /** A package is deleted with what lies in it, and the warning says so. */
  @Test
  void warningListsWhatLiesInThePackage() {
    DeletionWarning warning = new ModelDeletion(model, core).warning();

    assertEquals("Inside (2)", warning.groups().get(0).heading());
    assertEquals(List.of("class Customer", "class Order"), warning.groups().get(0).shownLines());
  }

  /** Of a long list only the first lines are shown, and the last line says how many are left out. */
  @Test
  void longListsAreCut() {
    for (int i = 0; i < 10; i++) {
      Classifier_LIMO other = model.createClassifier(core, ClassKind_V001.CLASS, "Other" + i);
      model.createRelation(RelationType_V001.EXTENDS, other.id(), customer.id());
    }

    DeletionWarningGroup relations = new ModelDeletion(model, customer).warning().groups().get(0);

    assertEquals(DeletionWarningGroup.MAX_LINES + 1, relations.shownLines().size());
    assertEquals("and 3 more", relations.shownLines().get(DeletionWarningGroup.MAX_LINES));
  }

  /** The class, its relations and its places go in one step, the notes of the diagrams stay without their anchors. */
  @Test
  void deletionTakesEverythingAlong() {
    new ModelDeletion(model, customer).perform();

    assertNull(model.find(customer.id()));
    assertNull(model.find(placed.id()));
    assertTrue(model.relations().isEmpty());
    assertFalse(overview.source.get().contains("Customer"), overview.source.get());
    assertFalse(overview.source.get().contains("association"), overview.source.get());
    assertFalse(overview.source.get().contains("anchor"), overview.source.get());
    assertTrue(overview.source.get().contains("about customers"), overview.source.get());
    assertTrue(overview.source.get().contains("class Order"), overview.source.get());
    assertFalse(billing.source.get().contains("Customer"), billing.source.get());
    assertEquals(ORDERS_ONLY, ordersOnly.source.get());
  }

  /** Undo brings back the class, the relation and the texts of the diagrams with one step. */
  @Test
  void undoRestoresEverything() {
    new ModelDeletion(model, customer).perform();

    model.undo();

    assertNotNull(model.find(customer.id()));
    assertNotNull(model.find(placed.id()));
    assertEquals(OVERVIEW, overview.source.get());
    assertEquals(BILLING, billing.source.get());
  }

  /** A relation which ends at an attribute of the deleted class goes too. */
  @Test
  void dependencyOnAttributeGoes() {
    Attribute_LIMO attribute = model.createAttribute(order, Visibility_V001.PRIVATE, "total", "int");
    Relation_LIMO dependency = model.createRelation(RelationType_V001.DEPENDENCY, customer.id(), attribute.id());

    new ModelDeletion(model, order).perform();

    assertNull(model.find(dependency.id()));
  }

  /** An association class goes with its link, and the relation stays where only the class is deleted. */
  @Test
  void associationClassKeepsRelation() {
    Classifier_LIMO link = model.createClassifier(core, ClassKind_V001.CLASS, "Link");
    model.createAssocLink(link.id(), placed.id());

    new ModelDeletion(model, link).perform();

    assertTrue(model.assocLinks().isEmpty());
    assertNotNull(model.find(placed.id()));
  }

  /** A relation asked for is not listed among what goes along, but the diagrams which place it are. */
  @Test
  void relationAskedForIsNotListedAsExtra() {
    DeletionWarning warning = new ModelDeletion(model, List.of(placed), null).warning();

    assertEquals("Delete relation \"Customer 1 -- * Order (association)\"?", warning.question());
    assertEquals(1, warning.groups().size());
    assertEquals(List.of("Overview"), warning.groups().get(0).shownLines());
  }

  /** The diagram of the editor which asks isn't listed, and isn't rewritten: the host stores what the editor reports. */
  @Test
  void askingDiagramIsLeftAlone() {
    ModelDeletion deletion = new ModelDeletion(model, List.of(customer), billing);

    assertEquals(List.of("Overview"), deletion.warning().groups().get(1).shownLines());
    deletion.perform();
    assertEquals(BILLING, billing.source.get());
  }

  /** Several classes at once are asked about in one question. */
  @Test
  void severalTargetsAreOneQuestion() {
    DeletionWarning warning = new ModelDeletion(model, List.of(customer, order), null).warning();

    assertEquals("Delete 2 elements?", warning.question());
  }

  /** The diagrams which are deleted with the package aren't rewritten and aren't listed as placing the class. */
  @Test
  void diagramsInsideDeletedPackageAreNotListed() {
    Package_LIMO sub = model.createPackage(model.root(), "Sub");
    model.createClassifier(sub, "44444444", ClassKind_V001.CLASS, "Inner");
    model.createDiagram(sub, ClassDiagramKind.KEYWORD, "Inside", "classdiagram {\n  class Inner (44444444) at(10, 10)\n}");

    DeletionWarning warning = new ModelDeletion(model, sub).warning();

    assertTrue(warning.groups().stream().noneMatch(group -> group.heading().startsWith("Placements")));
    assertEquals(List.of("class Inner", "diagram Inside"), warning.groups().get(0).shownLines());
  }
}

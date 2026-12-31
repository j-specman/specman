package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Placing classes of the model in a diagram: where they land, and which relations come with them. */
class ClassPlacementTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String CUSTOMER_ONLY = "classdiagram {\n  class Customer (11111111) at(10, 10)\n}";

  private ClassmanModel_LIMO model;
  private Classifier_LIMO customer;
  private Classifier_LIMO order;
  private Classifier_LIMO invoice;
  private Diagram_LIMO diagram;
  private ClassPlacement placement;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Shop", new Random(7));
    customer = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "Customer");
    order = model.createClassifier(model.root(), "22222222", ClassKind_V001.CLASS, "Order");
    invoice = model.createClassifier(model.root(), "33333333", ClassKind_V001.CLASS, "Invoice");
    model.createRelation("a0000001", RelationType_V001.ASSOCIATION, customer.id(), order.id());
    diagram = model.createDiagram(model.root(), "dddddd01", "classdiagram", "Overview", CUSTOMER_ONLY);
    placement = new ClassPlacement(model,
      new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(model))).classDiagram.renderer());
  }

  /** The class lands with its top left corner at the point, and the whole is one step for undo. */
  @Test
  void classLandsAtPoint() {
    model.discardHistory();

    placement.place(diagram, List.of(invoice), new Point(200, 80));

    assertTrue(diagram.source.get().contains("class Invoice (33333333) at(200, 80)"), diagram.source.get());
    model.undo();
    assertEquals(CUSTOMER_ONLY, diagram.source.get());
    assertFalse(model.canUndo());
  }

  /** A relation to a class which is there already comes with the new class. */
  @Test
  void relationToPlacedClassComesAlong() {
    placement.place(diagram, List.of(order), new Point(200, 10));

    assertTrue(diagram.source.get().contains("association (a0000001) 11111111 -- 22222222"), diagram.source.get());
  }

  /** A relation to a class which isn't there stays out. */
  @Test
  void relationToUnplacedClassStaysOut() {
    placement.place(diagram, List.of(invoice), new Point(200, 10));

    assertFalse(diagram.source.get().contains("a0000001"), diagram.source.get());
  }

  /** A relation which the user hid while both classes are there doesn't come back when another class is placed. */
  @Test
  void hiddenRelationStaysHidden() {
    diagram.source.set("classdiagram {\n  class Customer (11111111) at(10, 10)\n  class Order (22222222) at(200, 10)\n}");

    placement.place(diagram, List.of(invoice), new Point(400, 10));

    assertFalse(diagram.source.get().contains("a0000001"), diagram.source.get());
  }

  /** Classes which are placed together stand side by side, further apart than the width of the first one, and the
   * relations among them come along. */
  @Test
  void severalClassesSideBySide() {
    placement.place(diagram, List.of(order, invoice), new Point(200, 100));

    String source = diagram.source.get();
    ClassDiagramModel_V001 placed = new SourceRewriter_V001().read(source);
    PositionModel_V001 orderAt = placed.boxWithId("22222222").position;
    PositionModel_V001 invoiceAt = placed.boxWithId("33333333").position;
    assertEquals(200, orderAt.x);
    assertEquals(100, invoiceAt.y);
    assertEquals(100, orderAt.y);
    assertTrue(invoiceAt.x > 200 + ClassPlacement.GAP + 40, source);
    assertTrue(source.contains("a0000001"), source);
  }

  /** A class with long text is wider, and the next one stands further right. */
  @Test
  void widerClassPushesTheNextOneFurther() {
    Classifier_LIMO wide = model.createClassifier(model.root(), "44444444", ClassKind_V001.CLASS,
      "AVeryLongNameOfAClassWhichIsWide");
    placement.place(diagram, List.of(order, invoice), new Point(200, 100));
    int afterShort = new SourceRewriter_V001().read(diagram.source.get()).boxWithId("33333333").position.x;
    diagram.source.set(CUSTOMER_ONLY);

    placement.place(diagram, List.of(wide, invoice), new Point(200, 100));

    int afterWide = new SourceRewriter_V001().read(diagram.source.get()).boxWithId("33333333").position.x;
    assertTrue(afterWide > afterShort, afterWide + " " + afterShort);
  }

  /** A class which is there already isn't placed a second time. */
  @Test
  void placedClassIsLeftAlone() {
    placement.place(diagram, List.of(customer), new Point(300, 300));

    assertEquals(CUSTOMER_ONLY, diagram.source.get());
  }

  /** The kinds of relation come back as what they are. */
  @Test
  void relationKindsAreKept() {
    model.createRelation("a0000002", RelationType_V001.EXTENDS, invoice.id(), customer.id());
    model.createRelation("a0000003", RelationType_V001.COMPOSITION, customer.id(), invoice.id());

    placement.place(diagram, List.of(invoice), new Point(200, 10));

    String source = diagram.source.get();
    assertTrue(source.contains("extends (a0000002) 33333333 -> 11111111")
      || source.contains("extends (a0000002)"), source);
    assertTrue(source.contains("composition (a0000003)"), source);
  }

  /** An association class comes with its relation. */
  @Test
  void associationClassComesWithRelation() {
    model.createAssocLink("b0000001", invoice.id(), "a0000001");
    diagram.source.set("classdiagram {\n  class Customer (11111111) at(10, 10)\n  class Order (22222222) at(200, 10)\n"
      + "  association (a0000001) 11111111 -- 22222222\n}");

    placement.place(diagram, List.of(invoice), new Point(100, 200));

    assertTrue(diagram.source.get().contains("assocclass (b0000001) 33333333 -- a0000001"), diagram.source.get());
  }

  /** Both ends of a dragged relation are missing: the target stands below the source, further away than the gap which
   * a class on its own would have, and the whole is one step for undo. */
  @Test
  void relationEndsStandOneBelowTheOther() {
    Relation_LIMO invoiceToOrder = model.createRelation("a0000002", RelationType_V001.DEPENDENCY, invoice.id(),
      order.id());
    model.discardHistory();

    List<Classifier_LIMO> placed = placement.placeRelation(diagram, invoiceToOrder, new Point(200, 100));

    String source = diagram.source.get();
    ClassDiagramModel_V001 shown = new SourceRewriter_V001().read(source);
    PositionModel_V001 invoiceAt = shown.boxWithId("33333333").position;
    PositionModel_V001 orderAt = shown.boxWithId("22222222").position;
    assertEquals(List.of(invoice, order), placed);
    assertEquals(200, invoiceAt.x);
    assertEquals(100, invoiceAt.y);
    assertEquals(200, orderAt.x);
    assertTrue(orderAt.y > invoiceAt.y + ClassPlacement.STACK_GAP, source);
    assertTrue(source.contains("a0000002"), source);
    model.undo();
    assertEquals(CUSTOMER_ONLY, diagram.source.get());
    assertFalse(model.canUndo());
  }

  /** One end is placed already: only the other one is added, at the point. */
  @Test
  void relationBringsOnlyTheMissingEnd() {
    placement.placeRelation(diagram, model.relations().iterator().next(), new Point(300, 50));

    ClassDiagramModel_V001 shown = new SourceRewriter_V001().read(diagram.source.get());
    PositionModel_V001 customerAt = shown.boxWithId("11111111").position;
    PositionModel_V001 orderAt = shown.boxWithId("22222222").position;
    assertEquals(10, customerAt.x);
    assertEquals(10, customerAt.y);
    assertEquals(300, orderAt.x);
    assertEquals(50, orderAt.y);
    assertTrue(diagram.source.get().contains("a0000001"), diagram.source.get());
  }

  /** The user hid the relation while both classes are there: dragging it shows it again and places no class. */
  @Test
  void draggedRelationIsShownAgain() {
    String withoutRelation = "classdiagram {\n  class Customer (11111111) at(10, 10)\n"
      + "  class Order (22222222) at(200, 10)\n}";
    diagram.source.set(withoutRelation);

    List<Classifier_LIMO> placed = placement.placeRelation(diagram, model.relations().iterator().next(),
      new Point(400, 400));

    assertTrue(placed.isEmpty());
    assertTrue(diagram.source.get().contains("association (a0000001) 11111111 -- 22222222"), diagram.source.get());
  }

  /** A relation which is shown already leaves the diagram as it is. */
  @Test
  void shownRelationChangesNothing() {
    placement.place(diagram, List.of(order), new Point(200, 10));
    String before = diagram.source.get();

    placement.placeRelation(diagram, model.relations().iterator().next(), new Point(400, 400));

    assertEquals(before, diagram.source.get());
  }

  /** Other relations between the classes which are placed now come along, as with dropped classes. */
  @Test
  void otherRelationsBetweenPlacedClassesComeAlong() {
    Relation_LIMO invoiceToOrder = model.createRelation("a0000002", RelationType_V001.DEPENDENCY, invoice.id(),
      order.id());

    placement.placeRelation(diagram, invoiceToOrder, new Point(200, 100));

    assertTrue(diagram.source.get().contains("a0000001"), diagram.source.get());
    assertTrue(diagram.source.get().contains("a0000002"), diagram.source.get());
  }

  /** A relation from a class to itself needs that one class only. */
  @Test
  void selfRelationPlacesOneClass() {
    Relation_LIMO onInvoice = model.createRelation("a0000002", RelationType_V001.ASSOCIATION, invoice.id(),
      invoice.id());

    List<Classifier_LIMO> placed = placement.placeRelation(diagram, onInvoice, new Point(200, 100));

    assertEquals(List.of(invoice), placed);
    assertTrue(diagram.source.get().contains("a0000002"), diagram.source.get());
  }
}

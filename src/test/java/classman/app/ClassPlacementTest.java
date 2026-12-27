package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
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
}

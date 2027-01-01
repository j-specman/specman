package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.builder.ClassBuilder;
import classman.model.v001.builder.ClassmanModelBuilder;
import classman.model.v001.builder.DiagramBuilder;
import classman.model.v001.builder.PackageBuilder;
import classman.model.v001.shared.ChangeType_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** There are no links to diagrams which aren't there: deleting a diagram takes the links to it out of all other diagrams,
 * of every kind, and the user is told how many they are. */
class DiagramDeletionLinksTest {
  private static final String OVERVIEW_ID = "aaaaaaaa";
  private static final String FLOW_ID = "bbbbbbbb";
  private static final String MASK_ID = "cccccccc";
  private static final String CUSTOMER_ID = "11111111";
  private static final String TO_FLOW = "\"classman://#" + FLOW_ID + ",Flow\"";
  private static final String TO_MASK = "\"classman://#" + MASK_ID + ",Mask\"";
  private static final String TO_OVERVIEW = "\"classman://#" + OVERVIEW_ID + ",Overview\"";

  private static final String OVERVIEW = "classdiagram {\n  class Customer (" + CUSTOMER_ID + ") at(10, 10)\n"
    + "  link (c1c1c1c1) at(200, 10) <<sequencediagram>> " + TO_FLOW + "\n"
    + "  link (c2c2c2c2) at(300, 10) <<sketchdiagram>> " + TO_MASK + "\n"
    + "  anchor c1c1c1c1 -- " + CUSTOMER_ID + "\n}";
  private static final String FLOW = "sequencediagram {\n  lifeline A (a1a1a1a1) at(40)\n"
    + "  link (c3c3c3c3) at(200, 10) <<classdiagram>> " + TO_OVERVIEW + "\n"
    + "  link (c4c4c4c4) at(300, 10) <<sketchdiagram>> " + TO_MASK + "\n}";
  private static final String MASK = "sketchdiagram {\n  box (b1b1b1b1) at(10, 10) size(50, 30)\n"
    + "  link (c5c5c5c5) at(200, 10) <<sequencediagram>> " + TO_FLOW + "\n"
    + "  line from c5c5c5c5@25% to b1b1b1b1\n}";

  private ClassmanModel_LIMO model;
  private Diagram_LIMO overview;
  private Diagram_LIMO flow;
  private Diagram_LIMO mask;

  @BeforeEach
  void setUp() throws Exception {
    model = new ClassmanModelBuilder().name("Shop")
      .add(new PackageBuilder("Core", "c0c0c0c0").add(new ClassBuilder("Customer", CUSTOMER_ID)))
      .diagram(new DiagramBuilder(CLASS_KIND, "Overview", OVERVIEW).id(OVERVIEW_ID))
      .diagram(new DiagramBuilder(SEQUENCE_KIND, "Flow", FLOW).id(FLOW_ID))
      .diagram(new DiagramBuilder(SKETCH_KIND, "Mask", MASK).id(MASK_ID))
      .buildLiveModel();
    overview = model.find(OVERVIEW_ID, Diagram_LIMO.class);
    flow = model.find(FLOW_ID, Diagram_LIMO.class);
    mask = model.find(MASK_ID, Diagram_LIMO.class);
  }

  /** The warning counts the links to the diagram in all the others, with the diagram each stands in. */
  @Test
  void warningListsLinksOfAllKinds() {
    DeletionWarning warning = new ModelDeletion(model, flow).warning();

    assertEquals(1, warning.groups().size());
    assertEquals("Links to deleted diagrams (2)", warning.groups().get(0).heading());
    assertEquals(List.of("Overview: Flow", "Mask: Flow"), warning.groups().get(0).shownLines());
  }

  /** A diagram which nothing links to goes without a question. */
  @Test
  void diagramWithoutLinksToItNeedsNoWarning() throws Exception {
    Diagram_LIMO lonely = model.createDiagram(model.root(), CLASS_KIND, "Lonely", "classdiagram {\n}");

    assertNull(new ModelDeletion(model, lonely).warning());
  }

  /** A link to a diagram inside of the same package which goes is no extra: its diagram goes too. */
  @Test
  void linksOfDeletedDiagramsAreNotListed() {
    Package_LIMO all = model.createPackage(model.root(), "Views");
    model.move(overview, all, 0);
    model.move(flow, all, 1);
    model.move(mask, all, 2);

    DeletionWarning warning = new ModelDeletion(model, all).warning();

    assertTrue(warning.groups().stream().noneMatch(group -> group.heading().startsWith("Links")));
  }

  /** The links are taken out of every diagram which stays, with what hangs on them, and nothing else is touched. */
  @Test
  void deletionTakesLinksOut() {
    new ModelDeletion(model, flow).perform();

    assertFalse(overview.source.get().contains("c1c1c1c1"), overview.source.get());
    assertFalse(overview.source.get().contains("anchor"), overview.source.get());
    assertTrue(overview.source.get().contains("c2c2c2c2"), overview.source.get());
    assertFalse(mask.source.get().contains("c5c5c5c5"), mask.source.get());
    assertFalse(mask.source.get().contains("line from"), mask.source.get());
    assertTrue(mask.source.get().contains("box (b1b1b1b1)"), mask.source.get());
    assertNull(model.find(FLOW_ID));
  }

  /** A diagram which has no link to the deleted one keeps its text as the user wrote it. */
  @Test
  void otherDiagramsAreNotRewritten() {
    new ModelDeletion(model, overview).perform();

    assertEquals(MASK, mask.source.get());
    assertFalse(flow.source.get().contains("c3c3c3c3"), flow.source.get());
    assertTrue(flow.source.get().contains("c4c4c4c4"), flow.source.get());
  }

  /** Undo brings the diagram and the links back in one step. */
  @Test
  void undoBringsLinksBack() {
    new ModelDeletion(model, flow).perform();

    model.undo();

    assertEquals(OVERVIEW, overview.source.get());
    assertEquals(MASK, mask.source.get());
  }

  /** While changes are tracked, the diagram and all links to it are marked as removed, and nothing is deleted. */
  @Test
  void trackedDeletionMarksLinksToo() {
    new ModelDeletion(model, flow).markAsRemoved("yellow");

    assertEquals(ChangeType_V001.REMOVED, flow.change.get().type);
    assertTrue(overview.source.get().contains("link (c1c1c1c1) change(removed, yellow)"), overview.source.get());
    assertTrue(overview.source.get().contains("anchor change(removed, yellow) c1c1c1c1"), overview.source.get());
    assertFalse(overview.source.get().contains("link (c2c2c2c2) change"), overview.source.get());
    assertTrue(mask.source.get().contains("link (c5c5c5c5) change(removed, yellow)"), mask.source.get());
  }
}

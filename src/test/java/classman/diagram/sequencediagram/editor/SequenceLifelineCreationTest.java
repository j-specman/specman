package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A new lifeline is put into the diagram where it is dropped, gets its name typed at once, and the lifelines right of
 * it make room. The name of a lifeline can be changed. */
class SequenceLifelineCreationTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(250)\n"
    + "  message (aaaaaaa1) y=120 11111111 -> 22222222 \"call\"\n"
    + "  note (ccccccc1) at(500, 150) width=100 \"right\"\n"
    + "  note (ccccccc2) at(20, 250) width=100 \"left\"\n}";

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();

  private SequenceDiagramEditing newEditing() {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramLayout layout() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 parsed = new SequenceDiagramParser_V001().parse(editing.source());
    return host.renderer().laidOut(parsed);
  }

  private LifelineArea lifeline(String name) throws SequenceDiagramParseException {
    return layout().lifelineAreas.stream().filter(area -> name.equals(area.lifeline.name)).findFirst().orElseThrow();
  }

  private void create(int x, String name) {
    editing.newLifeline(x, LifelineKind_V001.LIFELINE);
    editing.completeLifeline(name);
  }

  private boolean isTooClose(String name) throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layout();
    LifelineModel_V001 lifeline = layout.lifelineAreas.stream().map(area -> area.lifeline)
      .filter(candidate -> name.equals(candidate.name)).findFirst().orElseThrow();
    return layout.isTooCloseToAnother(lifeline);
  }

  /** Dropped in the gap between two lifelines which is too narrow, the lifeline stands where it was dropped, and the
   * lifeline right of it moves right as far as it takes. One operation. The ones left of it stay. */
  @Test
  void lifelineDroppedBetweenTwoMakesRoom() throws SequenceDiagramParseException {
    double aBefore = lifeline("A").centerX();
    double bBefore = lifeline("B").centerX();

    create(200, "Gateway");

    LifelineArea added = lifeline("Gateway");
    assertEquals(200, added.centerX(), 1);
    assertEquals(aBefore, lifeline("A").centerX(), 0.5);
    assertTrue(lifeline("B").centerX() > bBefore, "B must have moved right");
    assertTrue(lifeline("B").head.x - added.head.getMaxX() >= LifelineArea.MIN_HEAD_DISTANCE - 0.5);
    assertEquals(1, host.reportedCount());
    assertFalse(isTooClose("Gateway"));
  }

  /** The notes with a position right of the drop move with the lifelines, the ones left of it stay. */
  @Test
  void notesRightOfThePlaceMoveAlong() throws SequenceDiagramParseException {
    double bBefore = lifeline("B").centerX();
    double rightBefore = layout().noteAreas.stream().filter(area -> "right".equals(area.note.text)).findFirst()
      .orElseThrow().frame.getX();

    create(200, "Gateway");

    double shift = lifeline("B").centerX() - bBefore;
    assertTrue(shift > 0);
    assertEquals(rightBefore + shift, layout().noteAreas.stream().filter(area -> "right".equals(area.note.text))
      .findFirst().orElseThrow().frame.getX(), 1);
    assertEquals(20, layout().noteAreas.stream().filter(area -> "left".equals(area.note.text)).findFirst()
      .orElseThrow().frame.getX(), 0.5);
  }

  /** Dropped right of all lifelines, there is room and nothing moves. */
  @Test
  void lifelineDroppedOnTheRightMovesNothing() throws SequenceDiagramParseException {
    double bBefore = lifeline("B").centerX();

    create(700, "Cache");

    assertEquals(700, lifeline("Cache").centerX(), 1);
    assertEquals(bBefore, lifeline("B").centerX(), 0.5);
  }

  /** Dropped on top of another lifeline, it is put right of it, at the least distance, and the other one's neighbors
   * are not hit: the dropped one is the new left one of those which are at the drop or right of it. */
  @Test
  void lifelineDroppedOnAHeadKeepsItsDistance() throws SequenceDiagramParseException {
    create(305, "Cache");

    assertFalse(isTooClose("Cache"));
    assertFalse(isTooClose("B"));
    assertFalse(isTooClose("A"));
  }

  /** Dropped at the very left, the head doesn't leave the diagram. */
  @Test
  void lifelineDroppedAtTheLeftEdgeStaysInside() throws SequenceDiagramParseException {
    create(0, "Browser");

    assertTrue(lifeline("Browser").head.x >= 0);
    assertFalse(isTooClose("Browser"));
    assertFalse(isTooClose("A"));
  }

  /** An actor is a lifeline shown as a figure: it is made the same way, with the name under the figure, and makes room
   * like any other. */
  @Test
  void actorIsMadeLikeALifeline() throws SequenceDiagramParseException {
    double bBefore = lifeline("B").centerX();

    editing.newLifeline(200, LifelineKind_V001.ACTOR);
    editing.completeLifeline("Customer");

    LifelineArea actor = lifeline("Customer");
    assertEquals(LifelineKind_V001.ACTOR, actor.lifeline.kind);
    assertTrue(editing.source().contains("actor"), editing.source());
    assertTrue(actor.nameText.y > 40, "The name stands under the figure");
    assertTrue(lifeline("B").centerX() > bBefore, "B must have moved right");
    assertFalse(isTooClose("Customer"));
    assertEquals(1, host.reportedCount());
  }

  /** Without a name there is no lifeline: nothing is reported, nothing has moved. */
  @Test
  void blankNameDropsTheLifeline() throws SequenceDiagramParseException {
    String before = editing.source();

    editing.newLifeline(200, LifelineKind_V001.LIFELINE);
    assertTrue(editing.hasPendingLifeline());
    editing.completeLifeline("  ");

    assertFalse(editing.hasPendingLifeline());
    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
    assertEquals(100, lifeline("A").centerX(), 0.5);
  }

  /** While changes are tracked the new lifeline is marked as added by the change set. */
  @Test
  void trackedLifelineIsMarkedAsAdded() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";

    create(700, "Cache");

    assertTrue(editing.source().contains("lifeline (") || editing.source().contains("lifeline Cache"));
    LifelineModel_V001 added = new SequenceDiagramParser_V001().parse(editing.source()).lifelines().stream()
      .filter(lifeline -> "Cache".equals(lifeline.name)).findFirst().orElseThrow();
    assertNotNull(added.change);
    assertEquals("yellow", added.change.changeSet);
  }

  /** The name of a lifeline can be changed, which is one operation. The same name or an empty one changes nothing. */
  @Test
  void lifelineNameCanBeChanged() throws SequenceDiagramParseException {
    editing.selectAt(new Point2D.Double(lifeline("A").head.getCenterX(), lifeline("A").head.getCenterY()), 4);
    LifelineModel_V001 a = editing.selectedLifeline();

    editing.setLifelineName(a, "A");
    editing.setLifelineName(a, "");
    assertEquals(0, host.reportedCount());
    editing.setLifelineName(a, "Alpha");

    assertEquals(1, host.reportedCount());
    assertEquals("Alpha", lifeline("Alpha").lifeline.name);
  }

  /** A double click on the name row of a head finds the lifeline, one on the line below it does not. */
  @Test
  void nameIsEditableInTheHead() throws SequenceDiagramParseException {
    LifelineArea a = lifeline("A");
    Point2D onName = new Point2D.Double(a.head.x + 3, a.nameText.getCenterY());

    editing.selectAt(onName, 4);

    assertEquals("A", editing.editableLifelineNameAt(onName).name);
    assertEquals(null, editing.editableLifelineNameAt(new Point2D.Double(a.centerX(), a.head.getMaxY() + 40)));
  }
}

package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the dot of a lost or found message sideways. */
class SequenceOpenEndMovingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(200)\n  lifeline B (22222222) at(500)\n"
    + "  async (aaaaaaa1) found -> 11111111 \"in\"\n"
    + "  async (aaaaaaa2) 22222222 -> lost \"out\"\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private MessageArea area(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
    return layout.messageAreas.stream().filter(candidate -> id.equals(candidate.message.id)).findFirst().orElseThrow();
  }

  private static Point2D dotOf(MessageArea area) {
    return new Point2D.Double(area.openEndX(), area.arrowY);
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  /** Pressing the dot selects the message and the same press starts the drag: the dot follows the mouse, wherever it was
   * grabbed. The place is written into the source as one operation. */
  @Test
  void foundDotFollowsTheMouse() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D dot = dotOf(area(editing, "aaaaaaa1"));

    editing.selectAt(at(dot.getX() + 2, dot.getY()), TOLERANCE);
    editing.startDrag(at(dot.getX() + 2, dot.getY()), TOLERANCE);
    editing.dragTo(at(dot.getX() - 15 + 2, dot.getY() + 50));
    editing.endDrag();

    assertEquals(Math.round(dot.getX()) - 15, area(editing, "aaaaaaa1").openEndX(), 1);
    assertEquals(1, host.reportedCount());
    assertTrue(editing.source().contains("found at("));
  }

  /** The dot of a lost message goes right as well. */
  @Test
  void lostDotMovesRight() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D dot = dotOf(area(editing, "aaaaaaa2"));

    editing.selectAt(dot, TOLERANCE);
    editing.startDrag(dot, TOLERANCE);
    editing.dragTo(at(dot.getX() + 70, dot.getY()));
    editing.endDrag();

    assertEquals(dot.getX() + 70, area(editing, "aaaaaaa2").openEndX(), 1);
  }

  /** The dot can't come closer to the lifeline than its minimum, but it may go over to the other side. */
  @Test
  void dotKeepsDistanceToLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D dot = dotOf(area(editing, "aaaaaaa1"));
    editing.selectAt(dot, TOLERANCE);
    editing.startDrag(dot, TOLERANCE);

    editing.dragTo(at(200 + 1, dot.getY()));
    editing.endDrag();
    assertEquals(200 + MessageArea.MIN_OPEN_END_DISTANCE, area(editing, "aaaaaaa1").openEndX(), 1);

    Point2D near = dotOf(area(editing, "aaaaaaa1"));
    editing.selectAt(near, TOLERANCE);
    editing.startDrag(near, TOLERANCE);
    editing.dragTo(at(200 - 60, near.getY()));
    editing.endDrag();
    assertEquals(200 - 60, area(editing, "aaaaaaa1").openEndX(), 1);
  }

  /** Cancelling the drag brings back the dot which had no place of its own. */
  @Test
  void cancelRestoresDefaultPlace() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D dot = dotOf(area(editing, "aaaaaaa1"));
    editing.selectAt(dot, TOLERANCE);
    editing.startDrag(dot, TOLERANCE);
    editing.dragTo(at(dot.getX() + 80, dot.getY()));

    assertTrue(editing.cancelDrag());

    assertEquals(dot.getX(), area(editing, "aaaaaaa1").openEndX(), 0.5);
    assertEquals(0, host.reportedCount());
    assertFalse(editing.source().contains("at(-"));
  }

  /** A press on the arrow, away from the dot, still drags the message up and down and leaves the dot where it is. */
  @Test
  void arrowDragDoesNotMoveDot() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    MessageArea before = area(editing, "aaaaaaa1");
    Point2D onArrow = at((before.fromX + before.toX) / 2, before.arrowY);

    editing.selectAt(onArrow, TOLERANCE);
    assertFalse(editing.isOnOpenEndOfSelectedMessage(onArrow, TOLERANCE));
    editing.startDrag(onArrow, TOLERANCE);
    editing.dragTo(at(onArrow.getX() + 50, onArrow.getY()));
    editing.endDrag();

    MessageModel_V001 message = new SequenceDiagramParser_V001().parse(editing.source()).messages().get(0);
    assertNull(message.openEndX);
  }
}

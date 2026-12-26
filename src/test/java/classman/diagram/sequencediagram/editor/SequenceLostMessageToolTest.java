package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool for a lost message: a press on a lifeline and a drag to free ground, where the dot is set. */
class SequenceLostMessageToolTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final double Y = 115;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa2) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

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

  private SequenceDiagramModel_V001 parsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private void press(double x) {
    editing.toggleSpecialTool(SpecialMessageTool.LOST);
    editing.startDrawing(new Point2D.Double(x, Y), TOLERANCE);
  }

  private void draw(double fromX, double toX) {
    press(fromX);
    editing.dragTo(new Point2D.Double(toX, Y));
    editing.endDrag();
  }

  /** The message is made as a pending one which ends in a dot where the mouse was let go, and it goes through the same
   * completion as every message: text, one operation, a bar at its start. */
  @Test
  void dragFromLifelineToFreeGroundMakesLostMessage() throws SequenceDiagramParseException {
    draw(400, 600);

    assertTrue(editing.hasPendingMessage());
    editing.completeMessage("dropped");
    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 lost = model.messages().get(2);
    assertEquals("dropped", lost.text);
    assertEquals(MessageKind_V001.ASYNC, lost.kind);
    assertEquals("22222222", lost.fromId);
    assertNull(lost.toId);
    assertEquals(600, lost.openEndX);
    assertEquals(2, model.activations().size());
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
  }

  /** The dot may be left of the lifeline too. */
  @Test
  void dotMayBeOnTheLeft() throws SequenceDiagramParseException {
    draw(400, 250);
    editing.completeMessage("dropped");

    assertEquals(250, parsed().messages().get(2).openEndX);
  }

  /** While the mouse is dragged to a place where the dot can be, the bar the message would get at its start is a ghost. */
  @Test
  void dragShowsGhostBarAtStart() throws SequenceDiagramParseException {
    press(400);
    editing.dragTo(new Point2D.Double(600, Y));

    SelectionMarks marks = editing.selectionMarks();

    assertEquals(1, marks.placeholders.size());
    assertEquals(0, marks.frames.size());
  }

  /** A click without a drag, or a let go close to the lifeline, makes no message. */
  @Test
  void letGoNearLifelineMakesNothing() throws SequenceDiagramParseException {
    draw(400, 400 + MessageArea.MIN_OPEN_END_DISTANCE - 5);

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }

  /** The dot is on free ground: letting go on another lifeline makes no message. */
  @Test
  void letGoOnLifelineMakesNothing() throws SequenceDiagramParseException {
    draw(400, 100);

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }

  /** A press on free ground starts nothing: the message leaves a lifeline. */
  @Test
  void pressOnFreeGroundStartsNothing() throws SequenceDiagramParseException {
    draw(250, 600);

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }
}

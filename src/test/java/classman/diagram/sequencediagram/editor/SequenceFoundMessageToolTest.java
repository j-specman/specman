package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool for a found message: a press on free ground sets the dot, dragging to a lifeline ends the message there. */
class SequenceFoundMessageToolTest {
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

  private void press(double x, double y) {
    editing.toggleSpecialTool(SpecialMessageTool.FOUND);
    editing.startDrawing(new Point2D.Double(x, y), TOLERANCE);
  }

  private void draw(double fromX, double toX) {
    press(fromX, Y);
    editing.dragTo(new Point2D.Double(toX, Y));
    editing.endDrag();
  }

  /** The message is made as a pending one with the dot where the press was, and it goes through the same completion as
   * every message: text, one operation, a bar where it ends. */
  @Test
  void dragFromFreeGroundToLifelineMakesFoundMessage() throws SequenceDiagramParseException {
    draw(250, 400);

    assertTrue(editing.hasPendingMessage());
    editing.completeMessage("alert");
    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 found = model.messages().get(2);
    assertEquals("alert", found.text);
    assertEquals(MessageKind_V001.ASYNC, found.kind);
    assertNull(found.fromId);
    assertEquals("22222222", found.toId);
    assertEquals(250, found.openEndX);
    assertEquals(2, model.activations().size());
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
  }

  /** A dot pressed next to the lifeline it ends at is moved out to the least distance, on its side. */
  @Test
  void dotKeepsDistanceToLifeline() throws SequenceDiagramParseException {
    draw(410, 400);
    editing.completeMessage("alert");

    assertEquals(400 + MessageArea.MIN_OPEN_END_DISTANCE, parsed().messages().get(2).openEndX, 0.5);
  }

  /** While the mouse is dragged, the head of the lifeline it is at is framed and the bar it would get is a ghost. */
  @Test
  void dragShowsHeadAndGhostBar() throws SequenceDiagramParseException {
    press(250, Y);
    editing.dragTo(new Point2D.Double(400, Y));

    SelectionMarks marks = editing.selectionMarks();

    assertEquals(1, marks.frames.size());
    assertEquals(1, marks.placeholders.size());
  }

  /** Where a bar runs at the lifeline, the message ends in it: the bar is framed and there is no ghost. */
  @Test
  void endsInRunningBar() throws SequenceDiagramParseException {
    ActivationArea bar = host.renderer().laidOut(parsed()).activationAreas.get(0);
    double y = bar.bar.getCenterY();
    editing.toggleSpecialTool(SpecialMessageTool.FOUND);
    editing.startDrawing(new Point2D.Double(250, y), TOLERANCE);
    editing.dragTo(new Point2D.Double(400, y));

    SelectionMarks marks = editing.selectionMarks();

    assertEquals(2, marks.frames.size());
    assertEquals(0, marks.placeholders.size());
  }

  /** A press on a lifeline or on a bar starts nothing: the dot is set on free ground. */
  @Test
  void pressOnLifelineOrBarStartsNothing() throws SequenceDiagramParseException {
    ActivationArea bar = host.renderer().laidOut(parsed()).activationAreas.get(0);

    press(100, Y);
    editing.dragTo(new Point2D.Double(400, Y));
    editing.endDrag();
    assertFalse(editing.hasPendingMessage());

    press(bar.bar.getCenterX(), bar.bar.getCenterY());
    editing.dragTo(new Point2D.Double(100, bar.bar.getCenterY()));
    editing.endDrag();
    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }

  /** Letting go away from every lifeline makes no message. */
  @Test
  void releaseAwayFromLifelineCancels() throws SequenceDiagramParseException {
    draw(250, 300);

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }
}

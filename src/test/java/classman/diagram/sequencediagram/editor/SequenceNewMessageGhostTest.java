package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** While a new message is drawn, the bars which it would get are shown: framed where a bar runs, dashed ghosts where a new
 * one would be made (rules 1 to 4 of the editor PDF). */
class SequenceNewMessageGhostTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  lifeline D (44444444) at(1000)\n"
    + "  message (aaaaaaa0) 22222222 -> 44444444 \"first\" arrives(bbbbbbb0)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa2) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb0) 44444444 from aaaaaaa0 to aaaaaaa0 extend=300\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private double rowY(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
    MessageArea call = layout.messageAreas.stream().filter(area -> "aaaaaaa1".equals(area.message.id)).findFirst()
      .orElseThrow();
    return call.arrowY;
  }

  private SelectionMarks draw(MessageKind_V001 kind, double fromX, double toX) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    double y = rowY(editing);
    editing.toggleMessageTool(kind);
    editing.startDrawing(new Point2D.Double(fromX, y), TOLERANCE);
    editing.dragTo(new Point2D.Double(toX, y));
    return editing.selectionMarks();
  }

  /** A call from a lifeline without a bar to one with a running bar: ghosts for the new bar at the start and for the
   * nested bar at the end, only the head is framed. */
  @Test
  void callShowsGhostsAtBothEnds() throws SequenceDiagramParseException {
    SelectionMarks marks = draw(MessageKind_V001.MESSAGE, 100, 1000);

    assertEquals(1, marks.frames.size());
    assertEquals(2, marks.placeholders.size());
  }

  /** An asynchronous message ends in the running bar: the bar is framed, and only the start gets a ghost. */
  @Test
  void asyncFramesTheRunningBar() throws SequenceDiagramParseException {
    SelectionMarks marks = draw(MessageKind_V001.ASYNC, 100, 1000);

    assertEquals(2, marks.frames.size());
    assertEquals(1, marks.placeholders.size());
  }

  /** Starting at a bar there is none for the start: the ghost is for the end only. */
  @Test
  void startAtBarHasNoStartGhost() throws SequenceDiagramParseException {
    SelectionMarks marks = draw(MessageKind_V001.ASYNC, 400, 100);

    assertEquals(1, marks.frames.size());
    assertEquals(1, marks.placeholders.size());
    assertTrue(marks.placeholders.get(0).getCenterX() < 150);
  }

  /** A create ends at the head of the lifeline: no bar and so no ghost there. */
  @Test
  void createGetsGhostOnlyAtStart() throws SequenceDiagramParseException {
    SelectionMarks marks = draw(MessageKind_V001.CREATE, 100, 700);

    assertEquals(1, marks.placeholders.size());
    assertTrue(marks.placeholders.get(0).getCenterX() < 150);
  }
}

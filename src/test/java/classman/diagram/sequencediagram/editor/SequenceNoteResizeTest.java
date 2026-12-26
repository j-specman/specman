package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ResizeSide;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceNoteResizeTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  note (aaaaaaa1) at(400, 200) width=100 \"placed\"\n}";
  private static final Point2D AT_RIGHT_SIDE = new Point2D.Double(500, 210);
  private static final Point2D AT_LEFT_SIDE = new Point2D.Double(400, 210);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing pressedAt(Point2D side) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);
    editing.selectAt(side, 4);
    editing.startDrag(side, 4);
    return editing;
  }

  private static SequenceNoteModel_V001 note(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 diagram = new SequenceDiagramParser_V001().parse(editing.source());
    return diagram.notes().get(0);
  }

  /** The sides of a note show where dragging changes the width. */
  @Test
  void sidesAreHandles() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, host);

    assertEquals(ResizeSide.RIGHT, editing.resizeSideAt(AT_RIGHT_SIDE, 4));
    assertEquals(ResizeSide.LEFT, editing.resizeSideAt(AT_LEFT_SIDE, 4));
    assertNull(editing.resizeSideAt(new Point2D.Double(450, 210), 4));
  }

  /** Dragging the right side gives the note the width which puts the side where the mouse is, the left side stays. */
  @Test
  void rightSideDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedAt(AT_RIGHT_SIDE);

    editing.dragTo(new Point2D.Double(560, 400));
    editing.endDrag();

    assertEquals(160, note(editing).width);
    assertEquals(400, note(editing).position.x);
    assertEquals(200, note(editing).position.y);
    assertEquals(1, host.reportedCount());
  }

  /** Dragging the left side moves the note too, the right side stays. */
  @Test
  void leftSideDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedAt(AT_LEFT_SIDE);

    editing.dragTo(new Point2D.Double(380, 210));
    editing.endDrag();

    assertEquals(120, note(editing).width);
    assertEquals(380, note(editing).position.x);
  }

  /** The note doesn't get narrower than its widest word needs, and its left side stops at the left edge of the diagram. */
  @Test
  void leastAndWidest() throws SequenceDiagramParseException {
    SequenceDiagramEditing narrow = pressedAt(AT_RIGHT_SIDE);
    narrow.dragTo(new Point2D.Double(0, 210));
    narrow.endDrag();

    assertTrue(note(narrow).width > 10 && note(narrow).width < 100, "width: " + note(narrow).width);

    SequenceDiagramEditing wide = pressedAt(AT_LEFT_SIDE);
    wide.dragTo(new Point2D.Double(-300, 210));
    wide.endDrag();

    assertEquals(0, note(wide).position.x);
    assertEquals(500, note(wide).position.x + note(wide).width);
  }

  /** Esc puts the width back, nothing is reported, and undo brings back the width after a finished drag. */
  @Test
  void cancelledAndUndone() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedAt(AT_RIGHT_SIDE);
    editing.dragTo(new Point2D.Double(560, 210));

    assertTrue(editing.cancelDrag());

    assertEquals(0, host.reportedCount());
    assertEquals(SOURCE, editing.source());

    editing.startDrag(AT_RIGHT_SIDE, 4);
    editing.dragTo(new Point2D.Double(560, 210));
    editing.endDrag();
    editing.undo();

    assertEquals(SOURCE, editing.source());
  }
}

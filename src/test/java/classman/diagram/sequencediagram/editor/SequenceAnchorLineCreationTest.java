package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceAnchorLineCreationTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(240)\n  lifeline C at(380)\n  message 11111111 -> 22222222 \"go\"\n"
    + "  note at(500, 200) width=100 \"placed\"\n}";
  private static final Point2D IN_NOTE = new Point2D.Double(550, 210);
  private static final Point2D ON_B = new Point2D.Double(240, 5);
  private static final Point2D ON_C = new Point2D.Double(380, 5);
  private static final Point2D ON_NOTHING = new Point2D.Double(900, 400);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(SOURCE, host);
  }

  private static SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** Arms the tool and draws from the note to the point. */
  private static void draw(SequenceDiagramEditing editing, Point2D to) {
    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, 4);
    editing.dragTo(to);
    editing.endDrag();
  }

  private static Point2D onArrow(SequenceDiagramEditing editing) {
    for (int y = 0; y < 300; y++) {
      Point2D point = new Point2D.Double(170, y);
      if (editing.editableMessageAt(point, 0.5) != null) {
        return point;
      }
    }
    throw new AssertionError("No message found");
  }

  /** While the line is drawn, the canvas gets the line from the note and a frame around what it would end at. */
  @Test
  void marksWhileDrawing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, 4);

    editing.dragTo(ON_B);

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getCenterX(), 0.001);
    assertEquals(ON_B.getX(), editing.selectionMarks().connectionLine.getX2(), 0.001);
  }

  /** A line drawn from a note to a lifeline is added as one operation, with the IDs it needs, and the tool goes away. */
  @Test
  void drawnToLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, ON_B);

    SequenceDiagramModel_V001 model = parsed(editing);
    AnchorLineModel_V001 line = model.anchorLines().get(0);
    assertEquals(model.notes().get(0).id, line.startId);
    assertNotNull(line.startId);
    assertEquals("22222222", line.targetId);
    assertNotNull(line.id);
    assertNull(line.change);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());

    editing.undo();

    assertEquals(SOURCE, editing.source());
  }

  /** A line can end at a message, which gets an ID if it has none. */
  @Test
  void drawnToMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, onArrow(editing));

    SequenceDiagramModel_V001 model = parsed(editing);
    assertNotNull(model.messages().get(0).id);
    assertEquals(model.messages().get(0).id, model.anchorLines().get(0).targetId);
  }

  /** A lifeline without an ID gets one to be the target. */
  @Test
  void lifelineGetsId() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, ON_C);

    SequenceDiagramModel_V001 model = parsed(editing);
    assertNotNull(model.lifelines().get(2).id);
    assertEquals(model.lifelines().get(2).id, model.anchorLines().get(0).targetId);
  }

  /** Released on nothing, no line is made and the tool stays armed. */
  @Test
  void releasedOnNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, ON_NOTHING);

    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertEquals(0, host.reportedCount());
    assertTrue(editing.isAnchorToolArmed());
  }

  /** A press which is not on a note starts no line. */
  @Test
  void startsOnlyAtNote() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.toggleAnchorTool();

    editing.startDrawing(ON_B, 4);
    editing.dragTo(ON_C);
    editing.endDrag();

    assertTrue(parsed(editing).anchorLines().isEmpty());
    assertEquals(0, host.reportedCount());
  }

  /** What the note is attached to already is no target. */
  @Test
  void attachedAlready() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    draw(editing, ON_B);

    editing.toggleAnchorTool();
    editing.startDrawing(IN_NOTE, 4);
    editing.dragTo(ON_B);

    assertTrue(editing.selectionMarks().frames.isEmpty());
    editing.endDrag();
    assertEquals(1, parsed(editing).anchorLines().size());
    assertEquals(1, host.reportedCount());
  }

  /** While changes are tracked the line is marked as added. */
  @Test
  void markedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    draw(editing, ON_B);

    AnchorLineModel_V001 line = parsed(editing).anchorLines().get(0);
    assertTrue(line.isAdded());
    assertEquals("yellow", line.change.changeSet);
  }

  /** Only one tool is armed at a time. */
  @Test
  void toolsExclude() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.toggleAnchorTool();
    assertTrue(editing.isAnchorToolArmed());
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    assertFalse(editing.isAnchorToolArmed());
    assertTrue(editing.isMessageToolArmed());
    editing.toggleAnchorTool();
    assertFalse(editing.isMessageToolArmed());
    editing.disarmTool();
    assertFalse(editing.isToolArmed());
  }
}

package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceMovingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private static SequenceDiagramModel_V001 parsed(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  /** Selects B, which stands at x = 240 (the middle of its head), and presses on its head. */
  private SequenceDiagramEditing pressedOnB() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    editing.selectAt(new Point2D.Double(240, 5));
    editing.startDrag(new Point2D.Double(240, 5));
    return editing;
  }

  /** The lifeline follows the mouse sideways, and the y of the mouse doesn't matter. */
  @Test
  void movedLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();

    editing.dragTo(new Point2D.Double(280, 90));

    assertEquals(240, editing.selectedArea().getX(), 0.001);
    assertEquals(0, editing.selectedArea().getY(), 0.001);

    editing.endDrag();

    assertEquals(280, parsed(editing.source()).lifelines().get(1).x);
    assertEquals(1, host.reportedCount());
  }

  /** The lifelines without a position keep the place they had: the one behind the moved lifeline doesn't follow it. */
  @Test
  void otherLifelinesStay() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();

    editing.dragTo(new Point2D.Double(540, 5));
    editing.endDrag();

    SequenceDiagramModel_V001 diagram = parsed(editing.source());
    assertEquals(100, diagram.lifelines().get(0).x);
    assertEquals(540, diagram.lifelines().get(1).x);
    assertEquals(380, diagram.lifelines().get(2).x);
  }

  /** A lifeline can't be dragged so far left that its head crosses the left edge of the diagram. */
  @Test
  void lifelineStopsAtLeftEdge() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline B (22222222) at(200)\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    editing.selectAt(new Point2D.Double(200, 5));
    editing.startDrag(new Point2D.Double(200, 5));

    editing.dragTo(new Point2D.Double(-500, 5));
    editing.endDrag();

    assertEquals(0, editing.selectedArea().getX(), 0.001);
  }

  /** A lifeline which is let go with its head over the head of another one jumps back, and the history gets no entry. */
  @Test
  void overlappingDropIsRejected() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();

    editing.dragTo(new Point2D.Double(100, 5));
    assertEquals(60, editing.selectedArea().getX(), 0.001);

    editing.endDrag();

    assertEquals(200, editing.selectedArea().getX(), 0.001);
    assertEquals(THREE_LIFELINES, editing.source());
    assertEquals(0, host.reportedCount());
    assertFalse(editing.canUndo());
  }

  /** The head of the moved lifeline over only a part of another head is rejected, a drop clear of it is fine. */
  @Test
  void partialOverlapIsRejectedButClearDropIsFine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();
    editing.dragTo(new Point2D.Double(330, 5));
    editing.endDrag();
    assertEquals(0, host.reportedCount());

    editing.startDrag(new Point2D.Double(240, 5));
    editing.dragTo(new Point2D.Double(280, 5));
    editing.endDrag();

    assertEquals(1, host.reportedCount());
    assertEquals(280, parsed(editing.source()).lifelines().get(1).x);
  }

  /** The heads of two lifelines keep at least 12 units between them, so that the frames of two added lifelines can't
   * overlap: 10 units are too close, 12 are fine. This holds with or without change marks. */
  @Test
  void headsKeepMinimumDistance() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();
    editing.dragTo(new Point2D.Double(190, 5));
    editing.endDrag();
    assertEquals(0, host.reportedCount());

    editing.startDrag(new Point2D.Double(240, 5));
    editing.dragTo(new Point2D.Double(192, 5));
    editing.endDrag();

    assertEquals(1, host.reportedCount());
    assertEquals(192, parsed(editing.source()).lifelines().get(1).x);
  }

  /** While a lifeline is dragged too close to another one, the drop is forbidden, which the user is told at once; moving
   * on to a fine place lifts that again. */
  @Test
  void tooCloseHeadForbidsTheDrop() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();

    editing.dragTo(new Point2D.Double(190, 5));
    assertTrue(editing.isDropForbidden());

    editing.dragTo(new Point2D.Double(192, 5));
    assertFalse(editing.isDropForbidden());
  }

  /** A click without a move is no operation, and the messages and everything else stay as they are. */
  @Test
  void clickWithoutMove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();

    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertFalse(editing.canUndo());
    assertEquals(1, parsed(editing.source()).messages().size());
  }

  /** A cancelled drag puts the lifeline back and reports nothing. */
  @Test
  void cancelledDrag() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();
    editing.dragTo(new Point2D.Double(440, 5));

    assertTrue(editing.cancelDrag());

    assertEquals(200, editing.selectedArea().getX(), 0.001);
    assertEquals(0, host.reportedCount());
    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** Undo takes back the move, redo does it again. */
  @Test
  void undoAndRedo() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = pressedOnB();
    editing.dragTo(new Point2D.Double(280, 5));
    editing.endDrag();

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());
    assertFalse(editing.canUndo());
    assertTrue(editing.canRedo());

    editing.redo();

    assertEquals(280, parsed(editing.source()).lifelines().get(1).x);
    assertFalse(editing.canRedo());
  }
}

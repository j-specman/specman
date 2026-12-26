package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceMessageTextMoveTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String HEAD = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222) at(400)\n";
  private static final String SOURCE = HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\"\n}";
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);

  private SequenceDiagramEditing editing(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(source, host);
  }

  private MessageArea area(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source())).messageAreas.get(0);
  }

  private MessageModel_V001 message(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source()).messages().get(0);
  }

  private static Point2D middleOfText(MessageArea area) {
    return new Point2D.Double(area.textArea.getCenterX(), area.textArea.getCenterY());
  }

  private static Point2D movedBy(Point2D point, double dx, double dy) {
    return new Point2D.Double(point.getX() + dx, point.getY() + dy);
  }

  /** Presses on the text, as the pointer does: selects the message and starts to drag. */
  private static Point2D pressOnText(SequenceDiagramEditing editing, MessageArea area) {
    Point2D middle = middleOfText(area);
    editing.selectAt(middle, TOLERANCE);
    editing.startDrag(middle, TOLERANCE);
    return middle;
  }

  /** Dragging the text puts its middle at the point of the arrow below the mouse, and above or below the arrow by the
   * distance of the mouse from it. One operation. */
  @Test
  void textDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    MessageArea area = area(editing);
    Point2D middle = pressOnText(editing, area);

    editing.dragTo(movedBy(middle, 60, -30));
    editing.endDrag();

    assertEquals(70, message(editing).textPlace.along);
    assertEquals(Math.round(area.arrowY - (middle.getY() - 30)), message(editing).textPlace.across);
    assertEquals(1, host.reportedCount());
  }

  /** A text which comes close to the middle of the arrow snaps to it. */
  @Test
  void snapsToTheMiddle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    Point2D middle = pressOnText(editing, area(editing));

    editing.dragTo(movedBy(middle, 3, -20));
    editing.endDrag();

    assertEquals(50, message(editing).textPlace.along);
  }

  /** Esc puts the text back, and nothing is reported. */
  @Test
  void cancelPutsTextBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    Point2D middle = pressOnText(editing, area(editing));
    editing.dragTo(movedBy(middle, 60, -30));

    assertTrue(editing.cancelDrag());

    assertNull(message(editing).textPlace);
    assertEquals(0, host.reportedCount());
  }

  /** A press on the arrow, away from the text, moves nothing. */
  @Test
  void arrowIsNoHandle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    Point2D onArrow = new Point2D.Double(150, area(editing).arrowY);
    editing.selectAt(onArrow, TOLERANCE);
    editing.startDrag(onArrow, TOLERANCE);

    editing.dragTo(movedBy(onArrow, 40, -40));
    editing.endDrag();

    assertNull(message(editing).textPlace);
    assertEquals(0, host.reportedCount());
  }

  /** A text which is dragged beyond the end of the arrow gets a place in units from the start, one which is dragged back
   * next to the arrow a place in percent again. */
  @Test
  void textBeyondTheEnd() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    Point2D middle = pressOnText(editing, area(editing));

    editing.dragTo(movedBy(middle, 400, -30));
    editing.endDrag();

    assertFalse(message(editing).textPlace.isPercent);
    assertTrue(message(editing).textPlace.along > 300, "along: " + message(editing).textPlace.along);
    assertTrue(editing.source().contains("\"go\" at(" + message(editing).textPlace.along + ", "), editing.source());

    MessageArea moved = area(editing);
    editing.startDrag(middleOfText(moved), TOLERANCE);
    editing.dragTo(movedBy(middleOfText(moved), -400, 0));
    editing.endDrag();

    assertTrue(message(editing).textPlace.isPercent);
  }

  /** The thin line joins a text which stands beyond the arrow to its end, slanted, from 30 units on. */
  @Test
  void leaderBeyondTheEnd() throws SequenceDiagramParseException {
    SequenceDiagramEditing far = editing(HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\" at(400, 10)\n}");
    SequenceDiagramEditing close = editing(HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\" at(310, 10)\n}");
    far.selectAt(middleOfText(area(far)), TOLERANCE);
    close.selectAt(middleOfText(area(close)), TOLERANCE);

    assertEquals(1, far.selectionMarks().leaders.size());
    assertEquals(400, far.selectionMarks().leaders.get(0).getX1(), 0.001);
    assertTrue(close.selectionMarks().leaders.isEmpty());
  }

  /** A message without a text has nothing to move. */
  @Test
  void noTextNoMove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(HEAD + "  message 11111111 -> 22222222\n}");
    MessageArea area = area(editing);
    editing.selectAt(middleOfText(area), TOLERANCE);

    assertNotNull(editing.selectedMessage());
    assertNull(editing.movableMessageTextAt(middleOfText(area)));
  }

  /** Only the text of the selected message can be moved, a press on another one selects that message. */
  @Test
  void onlySelectedTextMovable() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(SOURCE);
    MessageArea area = area(editing);

    assertNull(editing.movableMessageTextAt(middleOfText(area)));
    editing.selectAt(middleOfText(area), TOLERANCE);
    assertNotNull(editing.movableMessageTextAt(middleOfText(area)));
  }

  /** Giving the text back to the layout deletes its place, as one operation; without a place nothing happens. */
  @Test
  void automaticPosition() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing(HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\" at(30%, 25)\n}");
    assertTrue(editing.hasFixedTextPlace(message(editing)));
    editing.selectAt(middleOfText(area(editing)), TOLERANCE);
    editing.resetTextPlace(editing.selectedMessage());

    assertNull(message(editing).textPlace);
    assertEquals(1, host.reportedCount());
    editing.resetTextPlace(editing.selectedMessage());
    assertEquals(1, host.reportedCount());
  }

  /** A text which stands far from its arrow is joined to it by a thin line while the message is selected. */
  @Test
  void leaderOfFarText() throws SequenceDiagramParseException {
    String far = HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\" at(30%, 60)\n}";
    String near = HEAD + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\" at(30%, 10)\n}";
    SequenceDiagramEditing farEditing = editing(far);
    SequenceDiagramEditing nearEditing = editing(near);
    farEditing.selectAt(middleOfText(area(farEditing)), TOLERANCE);
    nearEditing.selectAt(middleOfText(area(nearEditing)), TOLERANCE);

    assertEquals(1, farEditing.selectionMarks().leaders.size());
    assertTrue(nearEditing.selectionMarks().leaders.isEmpty());
  }
}

package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.FragmentOperator_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.MessageArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A box which is pulled open around messages: it stops where it would cut one, and jumps to the mouse where it holds
 * what it touches completely. */
class SequenceFragmentTakeInTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n  lifeline C (33333333) at(380)\n"
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
    + "  message (aaaaaaa2) y=240 22222222 -> 33333333 \"cross\"\n"
    + "  message (aaaaaaa3) y=330 11111111 -> 22222222 \"inside\"\n}";
  private static final double PRESS_Y = 160;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = editingOn(host);

  private static SequenceDiagramEditing editingOn(RecordingSequenceEditorHost host) {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private Rectangle2D boxAfterDragTo(Point2D... mousePath) {
    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at(60, PRESS_Y), TOLERANCE);
    for (Point2D mouse : mousePath) {
      editing.dragTo(mouse);
    }
    Rectangle2D box = editing.selectionMarks().rubberBand;
    assertNotNull(box);
    return box;
  }

  private MessageArea crossMessage() {
    return host.renderer().laidOut(editing.model()).messageAreas.get(1);
  }

  /** A box over A and B meets the message from B to C and stops above it, though the mouse goes far below. */
  @Test
  void boxStopsAboveMessageItWouldCut() {
    Rectangle2D box = boxAfterDragTo(at(300, 380));

    assertTrue(box.getMaxY() < crossMessage().textArea.y, "The box ends above the text of the message");
  }

  /** Once the mouse is where the box covers C too, both messages below are held completely: the box is at the mouse. */
  @Test
  void boxJumpsToTheMouseWhereItHoldsTheMessage() {
    Rectangle2D box = boxAfterDragTo(at(300, 380), at(400, 380));

    assertEquals(380, box.getMaxY(), 0.5);
    assertTrue(box.getMaxX() > 380);
  }

  /** Back to a place where the message would be cut, the box stops again above it. */
  @Test
  void boxStopsAgainWhereTheMessageWouldBeCutAgain() {
    Rectangle2D box = boxAfterDragTo(at(400, 380), at(300, 380));

    assertTrue(box.getMaxY() < crossMessage().textArea.y);
  }

  /** The jump is over what is taken in only: a box which holds the lower message but cuts the one above stays above. */
  @Test
  void boxDoesNotJumpOverAMessageItCuts() {
    Rectangle2D box = boxAfterDragTo(at(300, 380), at(300, 395));

    assertTrue(box.getMaxY() < crossMessage().textArea.y);
  }

  /** Pressed only a little above a message, so that its text stands in the header row of the box, the box still takes the
   * message in: the header row is no obstacle, the message is pushed down below it when the fragment is made. */
  @Test
  void boxStartedJustAboveAMessageTakesItIn() {
    Rectangle2D frame = crossMessage().frame();
    double pressY = frame.getY() - FragmentArea.TOP_GAP - 3;
    assertTrue(frame.getY() - pressY < host.renderer().fragmentSizes().headerRowHeight(),
      "the press is so close that the message stands in the header row");

    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at(60, pressY), TOLERANCE);
    editing.dragTo(at(400, 380));
    Rectangle2D box = editing.selectionMarks().rubberBand;

    assertEquals(380, box.getMaxY(), 0.5);
  }

  /** Below the message which it holds, the box meets a fragment: it stops in front of it, it does not fall back to a place
   * in front of the message. */
  @Test
  void boxStopsInFrontOfAFragmentBelowTheMessageItHolds() throws SequenceDiagramParseException {
    String withFragment = "sequencediagram {\n"
      + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
      + "  message (aaaaaaa2) y=200 11111111 -> 22222222 \"inside\"\n"
      + "  fragment (fffffff1) y=320 opt covers 11111111 22222222 {\n"
      + "    operand (00000001) height=100 {\n    }\n  }\n}";
    RecordingSequenceEditorHost fragmentHost = new RecordingSequenceEditorHost(withFragment);
    SequenceDiagramEditing fragmentEditing = new SequenceDiagramEditing(withFragment, fragmentHost);
    Rectangle2D held = fragmentHost.renderer().laidOut(fragmentEditing.model()).messageAreas.get(1).frame();

    fragmentEditing.toggleFragmentTool(FragmentOperator_V001.OPT);
    fragmentEditing.startDrawing(at(60, PRESS_Y), TOLERANCE);
    fragmentEditing.dragTo(at(300, 500));
    Rectangle2D box = fragmentEditing.selectionMarks().rubberBand;

    assertTrue(box.getMaxY() > held.getMaxY(), "The box still holds the message");
    assertTrue(box.getMaxY() < 320, "The box ends in front of the fragment");
  }

  private static List<String> idsOf(OperandModel_V001 operand) {
    return operand.events.stream().map(event -> event.id).toList();
  }

  /** Letting go of a box which holds messages puts them into the first operand, in the order of the source, and leaves
   * the message above where it was. */
  @Test
  void heldMessagesGoIntoTheFirstOperand() {
    boxAfterDragTo(at(400, 380));
    editing.endDrag();

    FragmentModel_V001 fragment = editing.model().fragments().get(0);
    assertEquals(List.of("aaaaaaa2", "aaaaaaa3"), idsOf(fragment.operands.get(0)));
    assertEquals(List.of("aaaaaaa1"), editing.model().elements.stream().filter(MessageModel_V001.class::isInstance)
      .map(element -> ((MessageModel_V001) element).id).toList());
    assertEquals(1, host.reportedCount());
  }

  /** Nothing moves when the messages stand below the header row already, and the box is as it was drawn. */
  @Test
  void roomForTheHeldMessagesMovesNothing() {
    boxAfterDragTo(at(400, 380));
    editing.endDrag();

    FragmentModel_V001 fragment = editing.model().fragments().get(0);
    assertEquals(240, fragment.operands.get(0).events.get(0).y);
    assertEquals(330, fragment.operands.get(0).events.get(1).y);
    FragmentArea area = host.renderer().laidOut(editing.model()).areaOf(fragment);
    assertEquals(380, area.box.getMaxY(), 1);
  }

  /** A message in the header row of the box is pushed down below it, and what follows it moves along: the distance
   * between the two messages stays. */
  @Test
  void messageInTheHeaderRowIsPushedDownWithWhatFollows() {
    Rectangle2D frame = crossMessage().frame();
    double pressY = frame.getY() - FragmentArea.TOP_GAP - 3;
    editing.toggleFragmentTool(FragmentOperator_V001.OPT);
    editing.startDrawing(at(60, pressY), TOLERANCE);
    editing.dragTo(at(400, 420));
    editing.endDrag();

    FragmentModel_V001 fragment = editing.model().fragments().get(0);
    List<EventModel_V001> held = fragment.operands.get(0).events;
    assertEquals(2, held.size());
    assertTrue(held.get(0).y > 240, "The message moved down out of the header row");
    assertEquals(90, held.get(1).y - held.get(0).y);
    FragmentArea area = host.renderer().laidOut(editing.model()).areaOf(fragment);
    assertTrue(area.operands.get(0).contentTop <= held.get(0).y);
  }

  /** The first operand of an alt gets the room of the messages, and the box has room for the second one too: a box which
   * would leave it less than its least height does not hold the messages yet. */
  @Test
  void firstOperandTakesTheRoomOfTheMessages() {
    editing.toggleFragmentTool(FragmentOperator_V001.ALT);
    editing.startDrawing(at(60, PRESS_Y), TOLERANCE);
    editing.dragTo(at(400, 380));
    double stoppedAt = editing.selectionMarks().rubberBand.getMaxY();
    editing.dragTo(at(400, 460));
    editing.endDrag();

    FragmentModel_V001 fragment = editing.model().fragments().get(0);
    FragmentArea area = host.renderer().laidOut(editing.model()).areaOf(fragment);
    assertTrue(stoppedAt < 330, "At 380 the second operand has no room, so the lower message is not held");
    assertEquals(2, fragment.operands.size());
    assertEquals(List.of("aaaaaaa2", "aaaaaaa3"), idsOf(fragment.operands.get(0)));
    assertEquals(460, area.box.getMaxY(), 1);
    assertTrue(area.operands.get(0).box.getMaxY() > 330);
  }
}

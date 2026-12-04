package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the arrow of a message: the bar which it starts goes with it, and it stays within the bars it hangs at. */
class SequenceMessageMovingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final double FAR = 1000;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 33333333 \"work\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  return (aaaaaaa3) 33333333 -> 22222222 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa4) y=420 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa4\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa3\n}";
  private static final String SELF_CALL = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  async (aaaaaaa4) y=240 22222222 -> 33333333 \"notify\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa3) y=320 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa4 to aaaaaaa4\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private static ActivationArea bar(SequenceDiagramLayout layout, String id) {
    return layout.activationAreas.stream().filter(area -> id.equals(area.activation.id)).findFirst().orElseThrow();
  }

  private static MessageArea message(SequenceDiagramLayout layout, String id) {
    return layout.messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  /** Presses on the arrow of the message, near its start, and drags through the given distances from there. */
  private void drag(SequenceDiagramEditing editing, String id, double... distances)
      throws SequenceDiagramParseException {
    MessageArea area = message(layoutOf(editing), id);
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (double distance : distances) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
    }
  }

  /** The message which starts a bar takes the bar and every message at it along; the rest stays. One operation. */
  @Test
  void initiatingMessageTakesItsBarDown() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa2", 20);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(message(before, "aaaaaaa2").arrowY + 20, message(after, "aaaaaaa2").arrowY, 1);
    assertEquals(message(before, "aaaaaaa3").arrowY + 20, message(after, "aaaaaaa3").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb2").bar.getY() + 20, bar(after, "bbbbbbb2").bar.getY(), 1);
    assertEquals(message(before, "aaaaaaa4").arrowY, message(after, "aaaaaaa4").arrowY, 1);
    assertEquals(1, host.reportedCount());
    assertEquals("aaaaaaa2", editing.selectedMessage().id);
  }

  /** Down, the message stops above the bottom of the bar it hangs at, which is not lengthened. */
  @Test
  void stopsAtTheBottomOfTheBarItHangsAt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa2", FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(bar(before, "bbbbbbb1").bar.getMaxY(), bar(after, "bbbbbbb1").bar.getMaxY(), 1);
    assertEquals(bar(after, "bbbbbbb1").bar.getMaxY() - ActivationArea.NESTING_GAP, message(after, "aaaaaaa3").arrowY, 1);
    assertTrue(message(after, "aaaaaaa2").arrowY > message(before, "aaaaaaa2").arrowY);
  }

  /** A message which doesn't start the bar it hangs at moves alone, the bar stays; up it stops below the message
   * before it at its lifeline. */
  @Test
  void otherMessageMovesAloneAndStopsBelowTheOneBefore() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa3", -FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertTrue(message(after, "aaaaaaa3").arrowY < message(before, "aaaaaaa3").arrowY);
    assertTrue(message(after, "aaaaaaa3").arrowY > message(after, "aaaaaaa2").arrowY);
    assertEquals(message(before, "aaaaaaa2").arrowY, message(after, "aaaaaaa2").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb1").bar.getY(), bar(after, "bbbbbbb1").bar.getY(), 1);
  }

  /** The message which ends a bar can't go below it, the user lengthens the bar first. */
  @Test
  void endingMessageStaysAboveTheBottomOfItsBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    drag(editing, "aaaaaaa3", FAR);
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** A message which leaves the outer bar below the nested bar of a self message stops short of that bar when it is
   * dragged up: it never ends up hidden behind it. */
  @Test
  void stopsBelowTheNestedBarAbove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa4", -FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    ActivationArea inner = bar(after, "bbbbbbb2");
    assertTrue(message(after, "aaaaaaa4").arrowY < message(before, "aaaaaaa4").arrowY);
    assertEquals(inner.bar.getMaxY() + ActivationArea.NESTING_GAP, message(after, "aaaaaaa4").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb2").bar.getMaxY(), inner.bar.getMaxY(), 1);
  }

  /** Back where the mouse went down, nothing has changed. */
  @Test
  void backToTheStartChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();

    drag(editing, "aaaaaaa2", 30, 10, 0);
    editing.endDrag();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** A press which doesn't move only selects the message. */
  @Test
  void clickOnlySelects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    drag(editing, "aaaaaaa2");
    editing.endDrag();

    assertEquals("aaaaaaa2", editing.selectedMessage().id);
    assertEquals(0, host.reportedCount());
  }
}

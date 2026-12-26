package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceActivationResizeTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  lifeline C (33333333)\n";
  private static final String FOUR_MESSAGES = LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
    + "  message (aaaaaaa3) 11111111 -> 22222222\n  return (aaaaaaa4) 22222222 -> 11111111\n";
  private static final String CALL_RETURN_BAR = FOUR_MESSAGES
    + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
  private static final String WITHOUT_ID = LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
    + "  message 11111111 -> 22222222\n  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static ActivationModel_V001 activationOf(SequenceDiagramEditing editing, String id)
      throws SequenceDiagramParseException {
    return parse(editing.source()).activations().stream().filter(activation -> id.equals(activation.id)).findFirst()
      .orElseThrow();
  }

  private static ActivationArea activationOf(SequenceDiagramLayout layout, String id) {
    return layout.activationAreas.stream().filter(area -> id.equals(area.activation.id)).findFirst().orElseThrow();
  }

  private SequenceDiagramLayout layoutOf(RecordingSequenceEditorHost host, SequenceDiagramEditing editing)
      throws SequenceDiagramParseException {
    return host.renderer().laidOut(parse(editing.source()));
  }

  /** The bottom which the bar of the activation has if it ends at the message (counted from 0) and isn't extended. */
  private static double bottomAtMessage(SequenceDiagramLayout layout, String activationId, int messageIndex) {
    return ActivationArea.bottomEndingAt(activationOf(layout, activationId).bar.y, layout.messageAreas.get(messageIndex).arrowY);
  }

  /** Selects the bar, presses at its bottom, drags the bottom through the given y values one after the other and lets go. */
  private void dragBottom(RecordingSequenceEditorHost host, SequenceDiagramEditing editing, String id, double... ys)
      throws SequenceDiagramParseException {
    ActivationArea area = activationOf(layoutOf(host, editing), id);
    editing.selectAt(new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY()));
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getMaxY());
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    for (double y : ys) {
      editing.dragTo(new Point2D.Double(pressed.getX(), y));
    }
    editing.endDrag();
  }

  /** The bottom of the bar follows the mouse: it ends at the last message whose bar reaches no further down than the
   * mouse, and is extended by the rest. It is one operation, and the bar stays selected. */
  @Test
  void bottomFollowsTheMouse() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    SequenceDiagramLayout before = layoutOf(host, editing);
    double wanted = bottomAtMessage(before, "eeeeee01", 3) + 7;

    dragBottom(host, editing, "eeeeee01", wanted);

    ActivationModel_V001 activation = activationOf(editing, "eeeeee01");
    assertEquals("aaaaaaa4", activation.toId);
    assertEquals(7, activation.extension);
    assertEquals(wanted, activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY(), 0.001);
    assertEquals("eeeeee01", editing.selectedActivation().id);
    assertEquals(1, host.reportedCount());
  }

  /** A bar dragged down past messages of other lifelines ends at its own last message and is extended by the rest, so it
   * doesn't move when those messages are moved. */
  @Test
  void barIsNotAnchoredAtMessagesOfOtherLifelines() throws SequenceDiagramParseException {
    String source = LIFELINES
      + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
      + "  message (aaaaaaa3) 11111111 -> 33333333\n  message (aaaaaaa4) 11111111 -> 33333333\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    double wanted = bottomAtMessage(layoutOf(host, editing), "eeeeee01", 3) + 7;

    dragBottom(host, editing, "eeeeee01", wanted);

    ActivationModel_V001 activation = activationOf(editing, "eeeeee01");
    assertEquals("aaaaaaa2", activation.toId);
    assertEquals(wanted, activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY(), 0.001);
  }

  /** Between two rows the bar keeps the message it ends at and gets longer. */
  @Test
  void betweenTwoRowsTheBarGetsLonger() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    double wanted = bottomAtMessage(layoutOf(host, editing), "eeeeee01", 1) + 10;

    dragBottom(host, editing, "eeeeee01", wanted);

    assertEquals("aaaaaaa2", activationOf(editing, "eeeeee01").toId);
    assertEquals(10, activationOf(editing, "eeeeee01").extension);
  }

  /** The same mouse position gives the same bar, however the mouse got there, so the user can always get back: a drag
   * which ends where it started changes nothing and reports nothing. */
  @Test
  void backToTheStart() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    SequenceDiagramLayout layout = layoutOf(host, editing);
    double start = activationOf(layout, "eeeeee01").bar.getMaxY();

    dragBottom(host, editing, "eeeeee01", start + 100, start + 30, start);

    assertEquals("aaaaaaa2", activationOf(editing, "eeeeee01").toId);
    assertEquals(0, activationOf(editing, "eeeeee01").extension);
    assertEquals(0, host.reportedCount());
  }

  /** The bar follows the mouse as far down as the user wants, the lifelines grow with it and keep a stretch of dashed
   * line below the bar, as far below it as below the lowest bar of a diagram nobody stretched. */
  @Test
  void pullingFarDownGrowsTheLifelines() throws SequenceDiagramParseException {
    String single = LIFELINES + "  message (aaaaaaa1) 11111111 -> 22222222\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa1\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(single);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(single, host);
    SequenceDiagramLayout before = layoutOf(host, editing);
    double tail = before.lifelineAreaWithId("22222222").lineBottom - activationOf(before, "eeeeee01").bar.getMaxY();

    dragBottom(host, editing, "eeeeee01", 5000, 20000);

    SequenceDiagramLayout after = layoutOf(host, editing);
    assertEquals(20000, activationOf(after, "eeeeee01").bar.getMaxY(), 1);
    for (String lifelineId : new String[] {"11111111", "22222222", "33333333"}) {
      assertEquals(20000 + tail, after.lifelineAreaWithId(lifelineId).lineBottom, 1);
    }
  }

  /** In one drag the bar can be pulled far down and pushed back together again, so that the user can make room first
   * and give it up later. */
  @Test
  void pullDownAndPushBack() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    double start = activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY();

    dragBottom(host, editing, "eeeeee01", start + 3000, start);

    assertEquals("aaaaaaa2", activationOf(editing, "eeeeee01").toId);
    assertEquals(0, activationOf(editing, "eeeeee01").extension);
  }

  /** A lifeline which a delete message ends has a bottom, the bar stops at it. */
  @Test
  void barOnEndedLifelineStopsAtTheEnd() throws SequenceDiagramParseException {
    String source = LIFELINES + "  message (aaaaaaa1) 11111111 -> 22222222\n"
      + "  delete (aaaaaaa2) 11111111 -> 22222222\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa1\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    double end = layoutOf(host, editing).lifelineAreaWithId("22222222").lineBottom;

    dragBottom(host, editing, "eeeeee01", end + 500);

    SequenceDiagramLayout after = layoutOf(host, editing);
    assertTrue(activationOf(after, "eeeeee01").bar.getMaxY() <= after.lifelineAreaWithId("22222222").lineBottom + 0.001);
  }

  /** A press just below the bottom keeps the bar selected, and the bar doesn't jump while the mouse stays where it
   * was pressed. */
  @Test
  void pressBelowTheBottomDoesNotMoveIt() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    ActivationArea area = activationOf(layoutOf(host, editing), "eeeeee01");
    editing.selectAt(new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY()));
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getMaxY() + 3);

    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    editing.dragTo(pressed);
    editing.endDrag();

    assertEquals("eeeeee01", editing.selectedActivation().id);
    assertEquals(0, activationOf(editing, "eeeeee01").extension);
    assertEquals(0, host.reportedCount());
  }

  /** A bar can be shortened as far as the last message which touches its lifeline within it, no further. */
  @Test
  void shortestAtTheLastTouchingMessage() throws SequenceDiagramParseException {
    String source = LIFELINES + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
      + "  message (aaaaaaa3) 11111111 -> 33333333\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa3\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    SequenceDiagramLayout layout = layoutOf(host, editing);

    dragBottom(host, editing, "eeeeee01", 0);

    assertEquals("aaaaaaa2", activationOf(editing, "eeeeee01").toId);
    assertEquals(0, activationOf(editing, "eeeeee01").extension);
    assertEquals(bottomAtMessage(layout, "eeeeee01", 1),
      activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY(), 0.001);
  }

  /** A bar which holds another one doesn't end lower than a gap above the bottom of the bar which holds it. */
  @Test
  void innerBarKeepsAGap() throws SequenceDiagramParseException {
    String source = FOUR_MESSAGES + "  activation (eeeeee01) 22222222 from aaaaaaa2 to aaaaaaa3\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa4\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);

    dragBottom(host, editing, "eeeeee01", 10000);

    SequenceDiagramLayout layout = layoutOf(host, editing);
    assertEquals(activationOf(layout, "eeeeee02").bar.getMaxY() - ActivationArea.NESTING_GAP,
      activationOf(layout, "eeeeee01").bar.getMaxY(), 1);
  }

  /** The bar which holds another one doesn't end higher than a gap below the bottom of that one. */
  @Test
  void outerBarKeepsAGap() throws SequenceDiagramParseException {
    String source = FOUR_MESSAGES + "  message (aaaaaaa5) 11111111 -> 33333333\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa2 to aaaaaaa3 extend=30\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa5\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);

    dragBottom(host, editing, "eeeeee02", 0);

    SequenceDiagramLayout layout = layoutOf(host, editing);
    assertTrue(activationOf(layout, "eeeeee02").bar.getMaxY() >= activationOf(layout, "eeeeee01").bar.getMaxY()
      + ActivationArea.NESTING_GAP - 0.001);
  }

  /** A bar doesn't end inside the bar which follows it on its lifeline: it stops at its top, or reaches over it. */
  @Test
  void neverEndsInsideTheBarBelow() throws SequenceDiagramParseException {
    String source = FOUR_MESSAGES + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa3 to aaaaaaa4\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, host);
    ActivationArea below = activationOf(layoutOf(host, editing), "eeeeee02");

    dragBottom(host, editing, "eeeeee01", below.bar.y + 3);

    assertTrue(activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY() <= below.bar.y + 1);

    dragBottom(host, editing, "eeeeee01", below.bar.getMaxY() - 3);

    assertTrue(activationOf(layoutOf(host, editing), "eeeeee01").bar.getMaxY() >= below.bar.getMaxY() - 0.001);
  }

  /** A message without ID gets one when the bar ends at it, as the activation has to name it. */
  @Test
  void idForTheEndMessage() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITHOUT_ID);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITHOUT_ID, host);
    double wanted = bottomAtMessage(layoutOf(host, editing), "eeeeee01", 2);

    dragBottom(host, editing, "eeeeee01", wanted);

    String givenId = parse(editing.source()).messages().get(2).id;
    assertNotNull(givenId);
    assertEquals(givenId, activationOf(editing, "eeeeee01").toId);
  }

  /** The message loses the ID again when the bar moves on, so that letting go where the bar started changes nothing. */
  @Test
  void idTakenBackWhenTheBarMovesOn() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(WITHOUT_ID);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(WITHOUT_ID, host);
    SequenceDiagramLayout layout = layoutOf(host, editing);

    dragBottom(host, editing, "eeeeee01", bottomAtMessage(layout, "eeeeee01", 2),
      activationOf(layout, "eeeeee01").bar.getMaxY());

    assertNull(parse(editing.source()).messages().get(2).id);
    assertEquals(0, host.reportedCount());
  }

  /** Cancelling the drag puts the end and the extension back, and nothing is reported. */
  @Test
  void cancelledDragChangesNothing() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_RETURN_BAR);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_RETURN_BAR, host);
    ActivationArea area = activationOf(layoutOf(host, editing), "eeeeee01");
    editing.selectAt(new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY()));
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getMaxY());
    editing.startDrag(pressed, TOLERANCE);
    editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + 90));

    assertTrue(editing.cancelDrag());

    assertEquals("aaaaaaa2", activationOf(editing, "eeeeee01").toId);
    assertEquals(0, activationOf(editing, "eeeeee01").extension);
    assertEquals(0, host.reportedCount());
    assertFalse(editing.cancelDrag());
  }

  /** A bar which no change set has added doesn't end at a message which one has added, as rejecting would delete the
   * message and the bar with it. It gets longer instead. A bar which a change set has added does end there. */
  @Test
  void addedMessageIsNoEndForOldBar() throws SequenceDiagramParseException {
    String messages = LIFELINES
      + "  message (aaaaaaa1) 11111111 -> 22222222\n  return (aaaaaaa2) 22222222 -> 11111111\n"
      + "  message (aaaaaaa3) change(added, yellow) 11111111 -> 22222222\n";
    String oldBar = messages + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
    String newBar = messages + "  activation (eeeeee01) change(added, yellow) 22222222 from aaaaaaa1 to aaaaaaa2\n}";

    RecordingSequenceEditorHost hostOld = new RecordingSequenceEditorHost(oldBar);
    SequenceDiagramEditing editingOld = new SequenceDiagramEditing(oldBar, hostOld);
    dragBottom(hostOld, editingOld, "eeeeee01", bottomAtMessage(layoutOf(hostOld, editingOld), "eeeeee01", 2) + 4);

    RecordingSequenceEditorHost hostNew = new RecordingSequenceEditorHost(newBar);
    SequenceDiagramEditing editingNew = new SequenceDiagramEditing(newBar, hostNew);
    dragBottom(hostNew, editingNew, "eeeeee01", bottomAtMessage(layoutOf(hostNew, editingNew), "eeeeee01", 2) + 4);

    assertEquals("aaaaaaa2", activationOf(editingOld, "eeeeee01").toId);
    assertTrue(activationOf(editingOld, "eeeeee01").extension > 0);
    assertEquals("aaaaaaa3", activationOf(editingNew, "eeeeee01").toId);
  }
}

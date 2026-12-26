package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramSerializer_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LayoutProblems;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the arrow of a message: the bar which it starts goes with it, and it may leave the bars it hangs at. */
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
  private static final String EXTENDED_BAR = SOURCE.replace("to aaaaaaa3\n}", "to aaaaaaa3 extend=40\n}");
  private static final String SELF_CALL = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  async (aaaaaaa4) y=240 22222222 -> 33333333 \"notify\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa3) y=320 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa4 to aaaaaaa4\n}";

  private static final String LOAD_WITH_SELF_CALL = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 33333333 \"load\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  message (aaaaaaa3) 33333333 -> 33333333 \"look up\" leaves(bbbbbbb2) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa4) 33333333 -> 22222222 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa5) 22222222 -> 22222222 \"merge\" leaves(bbbbbbb1) arrives(bbbbbbb4)\n"
    + "  return (aaaaaaa6) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa6\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa4\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa3 to aaaaaaa3\n"
    + "  activation (bbbbbbb4) 22222222 from aaaaaaa5 to aaaaaaa5\n}";

  private static final String SELF_CALL_ENDS_ITS_BAR = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) y=100 22222222 -> 33333333 \"load\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  return (aaaaaaa4) y=200 33333333 -> 22222222 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa3) y=250 33333333 -> 33333333 \"look up\" leaves(bbbbbbb2) arrives(bbbbbbb3)\n"
    + "  message (aaaaaaa5) y=500 22222222 -> 22222222 \"merge\" leaves(bbbbbbb1) arrives(bbbbbbb4)\n"
    + "  return (aaaaaaa6) y=600 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa6\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa3 extend=90\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa3 to aaaaaaa3\n"
    + "  activation (bbbbbbb4) 22222222 from aaaaaaa5 to aaaaaaa5\n}";

  private static final String TWO_NOTIFIES = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  async (aaaaaaa2) 22222222 -> 33333333 \"first\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  async (aaaaaaa3) 22222222 -> 33333333 \"second\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa4) y=420 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa4\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa2\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa3 to aaaaaaa3\n}";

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

  /** A message which starts a bar with other messages at it is dragged like the bar (rules 5 to 8): nothing in the way is
   * a barrier, the bars of the other ends grow and what follows is pushed, and nothing is torn off however far it goes. */
  @Test
  void initiatingMessageMovesLikeItsBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa2", 300);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    List<String> order = model(editing).messages().stream().map(message -> message.id).toList();
    assertEquals(List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3", "aaaaaaa4"), order);
    assertEquals(before.activationAreas.size(), after.activationAreas.size());
    assertEquals(message(before, "aaaaaaa2").arrowY + 300, message(after, "aaaaaaa2").arrowY, 1);
    assertTrue(bar(after, "bbbbbbb1").bar.getMaxY() > bar(before, "bbbbbbb1").bar.getMaxY());
    assertEquals("bbbbbbb1", model(editing).messages().get(2).toActivationId);
  }

  /** Whatever follows a message with its bar is pushed down with it, however far it is dragged: the group never passes
   * a row of another lifeline which only stands above the mouse because it has not been pushed yet. */
  @Test
  void initiatingMessageDoesNotPassTheRowsWhichItPushes() throws SequenceDiagramParseException {
    List<String> expected = List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3", "aaaaaaa4", "aaaaaaa5", "aaaaaaa6");
    for (double distance = 10; distance <= 400; distance += 10) {
      SequenceDiagramEditing editing = editingOf(LOAD_WITH_SELF_CALL);

      drag(editing, "aaaaaaa2", distance);
      editing.endDrag();

      List<String> order = model(editing).messages().stream().map(message -> message.id).toList();
      assertEquals(expected, order, "distance " + distance);
    }
  }

  /** The return which ends a bar is dragged up over a self message at that bar, one distance after the other: whatever
   * the order is afterwards, the bar which the self message starts stays inside of the bar it leaves. */
  @Test
  void returnPulledUpOverASelfMessageLeavesNoBarOutside() throws SequenceDiagramParseException {
    for (double distance = 10; distance <= 200; distance += 10) {
      SequenceDiagramEditing editing = editingOf(LOAD_WITH_SELF_CALL);

      drag(editing, "aaaaaaa4", -distance);
      editing.endDrag();

      assertEquals(List.of(), LayoutProblems.of(layoutOf(editing)), "distance " + distance + "\n" + editing.source());
    }
  }

  /** The other way round: the self message is pulled down behind the return which ends its bar. */
  @Test
  void selfMessagePulledDownBehindTheReturnLeavesNoBarOutside() throws SequenceDiagramParseException {
    for (double distance = 10; distance <= 300; distance += 10) {
      SequenceDiagramEditing editing = editingOf(LOAD_WITH_SELF_CALL);

      drag(editing, "aaaaaaa3", distance);
      editing.endDrag();

      assertEquals(List.of(), LayoutProblems.of(layoutOf(editing)), "distance " + distance + "\n" + editing.source());
    }
  }

  /** The self message which ends its bar is pulled down past the bottom of that bar and the mouse goes on, down and up
   * again: all the time the diagram which is shown can be drawn, and with the mouse back where it went down it is as it
   * was, so the drag can be undone. */
  @Test
  void selfMessageAtTheEndOfItsBarCanBePulledAndReleasedAgain() throws Exception {
    SequenceDiagramEditing editing = editingOf(SELF_CALL_ENDS_ITS_BAR);
    String before = liveSourceOf(editing);
    MessageArea area = message(layoutOf(editing), "aaaaaaa3");
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);

    for (double distance : new double[] {50, 90, 100, 105, 110, 120, 160, 250, 300, 250, 160, 100, 50, 0}) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));

      String live = liveSourceOf(editing);
      String reason = "distance " + distance + "\n" + live;
      assertEquals(List.of(), LayoutProblems.of(host.renderer().laidOut(new SequenceDiagramParser_V001().parse(live))), reason);
    }
    assertEquals(before, liveSourceOf(editing));
  }

  /** @return the source of the model as the drag has it now, which the editing reports only when the drag ends */
  private static String liveSourceOf(SequenceDiagramEditing editing) throws Exception {
    java.lang.reflect.Field field = SequenceDiagramEditing.class.getDeclaredField("model");
    field.setAccessible(true);
    return new SequenceDiagramSerializer_V001().serialize((SequenceDiagramModel_V001) field.get(editing));
  }

  /** Pulled down to the end of the bar it hangs at, a message is held there: the source stays as it was. */
  @Test
  void heldAtTheEndOfItsBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();

    drag(editing, "aaaaaaa3", 10);

    editing.endDrag();
    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** Pulled on, a message which ends a bar tears off it (rule 11): the bar ends at the last message which stays at it,
   * and the message gets a short bar of its own where it was put. One operation. */
  @Test
  void endingMessageTearsOffItsBarAndGetsAShortOne() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa3", 60);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    ActivationModel_V001 shortened = model(editing).activations().stream()
      .filter(activation -> "bbbbbbb2".equals(activation.id)).findFirst().orElseThrow();
    assertEquals("aaaaaaa2", shortened.toId);
    assertEquals(before.activationAreas.size() + 1, after.activationAreas.size());
    ActivationArea own = after.activationOf(message(after, "aaaaaaa3").message, true);
    assertEquals("aaaaaaa3", own.activation.fromId);
    assertEquals("aaaaaaa3", own.activation.toId);
    assertEquals("33333333", own.activation.lifelineId);
    assertEquals(own.activation.id, model(editing).messages().get(2).fromActivationId);
    assertTrue(bar(after, "bbbbbbb2").bar.getMaxY() < message(after, "aaaaaaa3").arrowY);
    assertEquals(message(before, "aaaaaaa3").arrowY + 60, message(after, "aaaaaaa3").arrowY, 1);
    assertEquals(1, host.reportedCount());
  }

  /** Not yet below the line of the other message, a message is still held, the same up and down. */
  @Test
  void notTornBeforeTheMouseHasPassedTheLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing down = editingOf(TWO_NOTIFIES);
    SequenceDiagramLayout before = layoutOf(down);
    double toNext = message(before, "aaaaaaa3").arrowY - message(before, "aaaaaaa2").arrowY;
    drag(down, "aaaaaaa2", toNext - 3);
    down.endDrag();
    assertEquals("aaaaaaa2", model(down).messages().get(1).id);

    SequenceDiagramEditing up = editingOf(TWO_NOTIFIES);
    drag(up, "aaaaaaa3", -(toNext - 3));
    up.endDrag();
    assertEquals("aaaaaaa2", model(up).messages().get(1).id);
  }

  /** Tearing off a bar takes a good stretch of pulling, more than the way over the text of another message. */
  @Test
  void tearingOffABarTakesMorePullingThanASwap() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();

    drag(editing, "aaaaaaa3", 40);
    editing.endDrag();

    assertEquals(before, editing.source());
  }

  /** Torn off a bar, the message follows the mouse back up and goes into the bar again only when the mouse is at the bar
   * (not already where it was torn off). */
  @Test
  void staysTornOffWhileTheMouseComesBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa3", 70, 30);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(before.activationAreas.size() + 1, after.activationAreas.size());
    assertEquals(message(before, "aaaaaaa3").arrowY + 30, message(after, "aaaaaaa3").arrowY, 1);
  }

  /** The message which ends a bar moves inside the extension of the bar: the bottom of the bar stays where it is, the
   * bar is neither lengthened nor shortened by the drag, down or up. */
  @Test
  void endMessageMovesInsideItsBarWithoutResizingIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing down = editingOf(EXTENDED_BAR);
    SequenceDiagramLayout before = layoutOf(down);
    drag(down, "aaaaaaa3", 20);
    down.endDrag();
    SequenceDiagramLayout afterDown = layoutOf(down);
    assertEquals(message(before, "aaaaaaa3").arrowY + 20, message(afterDown, "aaaaaaa3").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb2").bar.getMaxY(), bar(afterDown, "bbbbbbb2").bar.getMaxY(), 1);

    SequenceDiagramEditing up = editingOf(EXTENDED_BAR);
    drag(up, "aaaaaaa3", -10);
    up.endDrag();
    SequenceDiagramLayout afterUp = layoutOf(up);
    assertEquals(bar(before, "bbbbbbb2").bar.getMaxY(), bar(afterUp, "bbbbbbb2").bar.getMaxY(), 1);
  }

  /** Escape takes everything back, the shortened bar and the cleared names too. */
  @Test
  void cancelAfterTearingOffRestoresEverything() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();

    drag(editing, "aaaaaaa3", 60);
    editing.cancelDrag();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** Torn off and pulled back in the same gesture, the message is where it was and nothing has changed. */
  @Test
  void tornOffAndBackChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();

    drag(editing, "aaaaaaa3", 60, 0);
    editing.endDrag();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** A self message is held by a wall: however far it is pulled, it doesn't leave its bar. */
  @Test
  void selfMessageStaysInItsBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa2", FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(before.activationAreas.size(), after.activationAreas.size());
    assertTrue(message(after, "aaaaaaa2").arrowY <= bar(after, "bbbbbbb1").bar.getMaxY());
  }

  /** The next message at a lifeline is a barrier: the message is held in front of it until the mouse is so far below the
   * line of the other message that the message fits there with its text, and then the order of the two is swapped. */
  @Test
  void swapsOnlyWhenPulledThroughTheNextMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing held = editingOf(TWO_NOTIFIES);
    SequenceDiagramLayout before = layoutOf(held);
    double toNext = message(before, "aaaaaaa3").arrowY - message(before, "aaaaaaa2").arrowY;

    drag(held, "aaaaaaa2", toNext - 3);
    held.endDrag();
    assertEquals("aaaaaaa2", model(held).messages().get(1).id);
    assertEquals("aaaaaaa3", model(held).messages().get(2).id);

    SequenceDiagramEditing justBelow = editingOf(TWO_NOTIFIES);
    drag(justBelow, "aaaaaaa2", toNext + 3);
    justBelow.endDrag();
    assertEquals("aaaaaaa2", model(justBelow).messages().get(1).id);

    SequenceDiagramEditing torn = editingOf(TWO_NOTIFIES);
    drag(torn, "aaaaaaa2", toNext + 40);
    torn.endDrag();

    assertEquals("aaaaaaa3", model(torn).messages().get(1).id);
    assertEquals("aaaaaaa2", model(torn).messages().get(2).id);
    SequenceDiagramLayout after = layoutOf(torn);
    assertTrue(message(after, "aaaaaaa2").arrowY > message(after, "aaaaaaa3").arrowY);
    assertEquals(1, host.reportedCount());
  }

  /** A message which leaves a bar in the middle of it tears through the return which ends the bar, and so out of the bar:
   * it goes behind the return and gets a short bar of its own on the lifeline. */
  @Test
  void notifyTearsOutOfTheBarBehindTheReturn() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa4", 150);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals("aaaaaaa3", model(editing).messages().get(2).id);
    assertEquals("aaaaaaa4", model(editing).messages().get(3).id);
    assertEquals(before.activationAreas.size() + 1, after.activationAreas.size());
    ActivationArea own = after.activationOf(message(after, "aaaaaaa4").message, true);
    assertEquals("22222222", own.activation.lifelineId);
    assertEquals("aaaaaaa4", own.activation.fromId);
    assertTrue(message(after, "aaaaaaa4").arrowY > bar(after, "bbbbbbb1").bar.getMaxY());
  }

  private SequenceDiagramModel_V001 model(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** A message which doesn't start the bar it hangs at moves alone, the bar stays; up it is held below the message
   * before it at its lifeline until the user pulls on. The one before it is over another stretch, so only its arrow counts and
   * the message may stand at the same height. */
  @Test
  void otherMessageMovesAloneAndStopsBelowTheOneBefore() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "aaaaaaa4", -(message(before, "aaaaaaa4").arrowY - message(before, "aaaaaaa3").arrowY));
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertTrue(message(after, "aaaaaaa4").arrowY < message(before, "aaaaaaa4").arrowY);
    assertTrue(message(after, "aaaaaaa4").arrowY >= message(after, "aaaaaaa3").arrowY);
    assertEquals("aaaaaaa4", model(editing).messages().get(3).id);
    assertEquals(message(before, "aaaaaaa2").arrowY, message(after, "aaaaaaa2").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb1").bar.getY(), bar(after, "bbbbbbb1").bar.getY(), 1);
  }


  /** A message which leaves the outer bar below the nested bar of a self message is held short of that bar when it is
   * dragged up: it doesn't end up hidden behind it unless the user pulls on. */
  @Test
  void stopsBelowTheNestedBarAbove() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    double toNestedBar = message(before, "aaaaaaa4").arrowY
      - (bar(before, "bbbbbbb2").bar.getMaxY() + ActivationArea.NESTING_GAP);
    drag(editing, "aaaaaaa4", -(toNestedBar + 5));
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    ActivationArea inner = bar(after, "bbbbbbb2");
    assertTrue(message(after, "aaaaaaa4").arrowY < message(before, "aaaaaaa4").arrowY);
    assertEquals(inner.bar.getMaxY() + ActivationArea.NESTING_GAP, message(after, "aaaaaaa4").arrowY, 1);
    assertEquals(bar(before, "bbbbbbb2").bar.getMaxY(), inner.bar.getMaxY(), 1);
  }

  /** The previous message at a lifeline is a barrier up as well: the message is swapped with it when it is pulled
   * through, and it is held below it until then. */
  @Test
  void swapsUpwardsWhenPulledThroughThePreviousMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_NOTIFIES);
    SequenceDiagramLayout before = layoutOf(editing);
    double toPrevious = message(before, "aaaaaaa3").arrowY - message(before, "aaaaaaa2").arrowY;

    drag(editing, "aaaaaaa3", -(toPrevious + 200));
    editing.endDrag();

    List<String> order = model(editing).messages().stream().map(message -> message.id).toList();
    assertTrue(order.indexOf("aaaaaaa3") < order.indexOf("aaaaaaa2"));
    SequenceDiagramLayout after = layoutOf(editing);
    assertTrue(message(after, "aaaaaaa3").arrowY < message(after, "aaaaaaa2").arrowY);
  }

  /** The second message of a diagram can be pulled up over the first one, the message which starts the bar of the first:
   * it leaves the bar it hung at and goes before the call. */
  @Test
  void secondMessageTearsUpOverTheFirst() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_NOTIFIES);
    SequenceDiagramLayout before = layoutOf(editing);
    double toFirst = message(before, "aaaaaaa2").arrowY - message(before, "aaaaaaa1").arrowY;

    drag(editing, "aaaaaaa2", -(toFirst + 200));
    editing.endDrag();

    assertEquals("aaaaaaa2", model(editing).messages().get(0).id);
    assertEquals("aaaaaaa1", model(editing).messages().get(1).id);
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

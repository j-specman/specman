package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dragging the body of a bar: the bar takes its messages along, what follows moves with it, and a bar which a self
 * message started stays within its outer bar. */
class SequenceBarMovingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final double FAR = 1000;
  private static final String TWO_CALLS = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n  return (aaaaaaa2) 22222222 -> 11111111\n"
    + "  message (aaaaaaa3) 11111111 -> 22222222 \"two\"\n  return (aaaaaaa4) 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa3 to aaaaaaa4\n}";
  private static final String SELF_CALL = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  async (aaaaaaa4) y=240 22222222 -> 33333333 \"notify\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa3) y=320 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa2 to aaaaaaa2\n"
    + "  activation (bbbbbbb3) 33333333 from aaaaaaa4 to aaaaaaa4\n}";

  private static final String SELF_CALL_BEFORE_RETURN = "sequencediagram {\n"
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

  private static double arrowY(SequenceDiagramLayout layout, String id) {
    return layout.messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow().arrowY;
  }

  /** Selects the bar, presses at the middle of its body and drags through the given distances from there. */
  private Point2D drag(SequenceDiagramEditing editing, String id, double... distances)
      throws SequenceDiagramParseException {
    ActivationArea area = bar(layoutOf(editing), id);
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY());
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    for (double distance : distances) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
    }
    return pressed;
  }

  /** The bar goes down with all its messages; what follows moves down only as far as it must, keeping the distances
   * between its own messages. The bar stays selected, and it is one operation. */
  @Test
  void barTakesMessagesAndFollowersDown() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "bbbbbbb1", 40);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(arrowY(before, "aaaaaaa1") + 40, arrowY(after, "aaaaaaa1"), 1);
    assertEquals(arrowY(before, "aaaaaaa2") + 40, arrowY(after, "aaaaaaa2"), 1);
    assertEquals(bar(before, "bbbbbbb1").bar.getY() + 40, bar(after, "bbbbbbb1").bar.getY(), 1);
    assertTrue(arrowY(after, "aaaaaaa3") > arrowY(after, "aaaaaaa2"));
    assertEquals(arrowY(before, "aaaaaaa4") - arrowY(before, "aaaaaaa3"),
      arrowY(after, "aaaaaaa4") - arrowY(after, "aaaaaaa3"), 1);
    assertEquals("bbbbbbb1", editing.selectedActivation().id);
    assertEquals(1, host.reportedCount());
  }

  /** Moving the mouse back to where it went down puts everything back, and nothing is reported. */
  @Test
  void backToTheStartChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);
    String before = editing.source();

    drag(editing, "bbbbbbb1", 40, 15, 0);
    editing.endDrag();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** Cancelling the drag puts everything back. */
  @Test
  void cancelPutsEverythingBack() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);
    String before = editing.source();

    drag(editing, "bbbbbbb1", 60);

    assertTrue(editing.cancelDrag());
    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** Up, the bar stops below the message before it on its lifeline, which stays, and nothing else is pulled along. */
  @Test
  void barStopsBelowTheMessageBeforeIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "bbbbbbb2", -FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertTrue(arrowY(after, "aaaaaaa3") < arrowY(before, "aaaaaaa3"));
    assertTrue(arrowY(after, "aaaaaaa3") > arrowY(after, "aaaaaaa2"));
    assertEquals(arrowY(before, "aaaaaaa2"), arrowY(after, "aaaaaaa2"), 1);
  }

  /** The order of the messages on a lifeline is what the user draws: a bar which is dragged far down keeps its order. */
  @Test
  void orderOfMessagesIsKept() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);

    drag(editing, "bbbbbbb1", FAR);
    editing.endDrag();

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    assertEquals("aaaaaaa1", model.messages().get(0).id);
    assertEquals("aaaaaaa4", model.messages().get(3).id);
    assertEquals("aaaaaaa3", model.messages().get(2).id);
  }

  /** A bar which a self message started never covers an arrow end which hangs at its outer bar below it: dragged far
   * down it pushes the later messages of the outer bar down, and the outer bar gets longer with them. */
  @Test
  void nestedBarPushesTheOuterBarsLaterMessages() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "bbbbbbb2", 100);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    ActivationArea outer = bar(after, "bbbbbbb1");
    ActivationArea inner = bar(after, "bbbbbbb2");
    assertTrue(inner.bar.getY() > bar(before, "bbbbbbb2").bar.getY());
    assertTrue(arrowY(after, "aaaaaaa4") >= inner.bar.getMaxY() + ActivationArea.NESTING_GAP - 1);
    assertTrue(arrowY(after, "aaaaaaa3") > arrowY(after, "aaaaaaa4"));
    assertTrue(outer.bar.getMaxY() > bar(before, "bbbbbbb1").bar.getMaxY());
    assertTrue(inner.bar.getMaxY() <= outer.bar.getMaxY() - ActivationArea.NESTING_GAP + 1);
  }

  /** Dragged only a little, the nested bar stays above the arrow end and nothing else moves. */
  @Test
  void nestedBarWithRoomPushesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);
    SequenceDiagramLayout before = layoutOf(editing);

    drag(editing, "bbbbbbb2", 5);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(arrowY(before, "aaaaaaa4"), arrowY(after, "aaaaaaa4"), 1);
    assertEquals(arrowY(before, "aaaaaaa3"), arrowY(after, "aaaaaaa3"), 1);
    assertEquals(bar(before, "bbbbbbb2").bar.getY() + 5, bar(after, "bbbbbbb2").bar.getY(), 1);
  }

  /** The nested bar can be dragged up again, but not above the message which started the outer bar. */
  @Test
  void nestedBarStaysBelowTheStartOfItsOuterBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SELF_CALL);

    drag(editing, "bbbbbbb2", -FAR);
    editing.endDrag();

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(arrowY(after, "aaaaaaa1") + ActivationArea.NESTED_START_GAP, arrowY(after, "aaaaaaa2"), 1);
    assertTrue(bar(after, "bbbbbbb2").bar.getY() >= bar(after, "bbbbbbb1").bar.getY());
  }

  /** However far the nested bar is dragged down, past the message which ends its outer bar and past rows of other
   * lifelines, its self message stays in front of that message and inside of the outer bar, which gets longer. */
  @Test
  void nestedBarStaysInItsOuterBarPastUnrelatedRows() throws SequenceDiagramParseException {
    for (double distance : new double[] {40, 80, 110, 160, 300}) {
      SequenceDiagramEditing editing = editingOf(SELF_CALL_BEFORE_RETURN);

      drag(editing, "bbbbbbb3", distance);
      editing.endDrag();

      SequenceDiagramLayout after = layoutOf(editing);
      List<String> order = new SequenceDiagramParser_V001().parse(editing.source()).messages().stream()
        .map(message -> message.id).toList();
      String reason = "distance " + distance;
      assertTrue(order.indexOf("aaaaaaa3") < order.indexOf("aaaaaaa4"), reason);
      ActivationArea outer = bar(after, "bbbbbbb2");
      assertTrue(outer.bar.getY() <= arrowY(after, "aaaaaaa3") && arrowY(after, "aaaaaaa3") <= outer.bar.getMaxY(), reason);
    }
  }

  /** A press on the body without moving only selects the bar. */
  @Test
  void clickOnlySelects() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_CALLS);

    drag(editing, "bbbbbbb1");
    editing.endDrag();

    assertEquals("bbbbbbb1", editing.selectedActivation().id);
    assertFalse(host.reportedCount() > 0);
  }
}

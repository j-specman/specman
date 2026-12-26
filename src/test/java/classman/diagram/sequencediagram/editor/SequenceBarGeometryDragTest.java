package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The drag of a bar with its messages on the geometry, looked at in the middle of the drag, at every mouse position: the
 * diagram is settled, what stands above the bar does not move, and the way back gives the start back. */
class SequenceBarGeometryDragTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String THREE_CALLS = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n  return (aaaaaaa2) 22222222 -> 11111111\n"
    + "  message (aaaaaaa3) 11111111 -> 22222222 \"two\"\n  return (aaaaaaa4) 22222222 -> 11111111\n"
    + "  message (aaaaaaa5) 11111111 -> 22222222 \"three\"\n  return (aaaaaaa6) 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n"
    + "  activation (bbbbbbb2) 22222222 from aaaaaaa3 to aaaaaaa4\n"
    + "  activation (bbbbbbb3) 22222222 from aaaaaaa5 to aaaaaaa6\n}";
  /** The call and its return stand on both sides of a fragment with a roomy operand and a message of other lifelines. */
  private static final String CALL_AROUND_FRAGMENT = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n"
    + "  lifeline C (33333333) at(500)\n  lifeline D (44444444) at(700)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
    + "  fragment (fffffff1) opt covers 11111111 22222222 33333333 44444444 {\n"
    + "    operand (00000001) height=200 \"x\" {\n      message (aaaaaaa2) 33333333 -> 44444444 \"inside\"\n    }\n  }\n"
    + "  return (aaaaaaa3) 22222222 -> 11111111\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n}";

  private RecordingSequenceEditorHost host;
  private SequenceSettler settler;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    settler = new SequenceSettler(diagram -> host.renderer().laidOut(diagram));
    return new SequenceDiagramEditing(source, host);
  }

  /** The y of every row by its ID, in the order of the source; null for a row which has none. */
  private static Map<String, Integer> rowYs(SequenceDiagramModel_V001 model) {
    Map<String, Integer> ys = new LinkedHashMap<>();
    for (EventModel_V001 row : model.rows()) {
      ys.put(((AbstractElementModel_V001) row).id, row.y);
    }
    return ys;
  }

  private static boolean hasYs(Map<String, Integer> ys) {
    return ys.values().stream().allMatch(y -> y != null);
  }

  private static boolean holds(FragmentModel_V001 fragment, String messageId) {
    return fragment.contents().stream().anyMatch(element -> messageId.equals(element.id));
  }

  private Point2D press(SequenceDiagramEditing editing, String barId) {
    SequenceDiagramLayout layout = editing.layout();
    ActivationArea area = layout.activationAreas.stream().filter(a -> barId.equals(a.activation.id)).findFirst()
      .orElseThrow();
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getCenterY());
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    return pressed;
  }

  /** Drags in steps of 3 units from the press point to the distance, and checks at every position that the diagram is
   * settled and that nothing has moved which stood above the first message of the bar: the scan of the mouse path. */
  private void scan(String barId, String firstMessageId, double distance) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_CALLS);
    SequenceDiagramModel_V001 settledStart = new SequenceDiagramParser_V001().parse(THREE_CALLS);
    settler.settle(settledStart);
    Map<String, Integer> start = rowYs(settledStart);
    Point2D pressed = press(editing, barId);
    int steps = (int) Math.abs(distance / 3);
    int written = 0;
    for (int step = 1; step <= steps; step++) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + Math.signum(distance) * 3 * step));
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      written++;
      assertTrue(settler.isSettled(editing.model()), "settled at step " + step);
      List<String> order = new ArrayList<>(now.keySet());
      for (Map.Entry<String, Integer> row : start.entrySet()) {
        if (row.getValue() < start.get(firstMessageId) - 1) {
          assertEquals(row.getValue(), now.get(row.getKey()), row.getKey() + " moved at step " + step);
        }
      }
      assertEquals(List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3", "aaaaaaa4", "aaaaaaa5", "aaaaaaa6"), order,
        "order at step " + step);
    }
    assertTrue(written > steps / 3, "the bar has moved at most positions");
    editing.endDrag();
    assertNotEquals(THREE_CALLS, editing.source());
  }

  /** The first bar pulled down through the others: settled at every position, the order on the lifeline is kept. */
  @Test
  void pathDownThroughTheOtherCalls() throws SequenceDiagramParseException {
    scan("bbbbbbb1", "aaaaaaa1", 300);
  }

  /** The last bar pulled up: it stops below the one before it, nothing above it moves. */
  @Test
  void pathUpToTheCallBeforeIt() throws SequenceDiagramParseException {
    scan("bbbbbbb3", "aaaaaaa5", -300);
  }

  /** Down and back to where it was gives the start back: nothing is written. */
  @Test
  void wayBackRestoresTheStart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_CALLS);
    String before = editing.source();
    Point2D pressed = press(editing, "bbbbbbb2");

    for (int distance : new int[] {20, 60, 120, 60, 20, 0}) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
    }
    editing.endDrag();

    assertEquals(before, editing.source());
  }

  private Map<String, Integer> rowYsOfSource(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return rowYs(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  /** With room above the first call (it was pulled down, the others went with it), the last call is pulled up: it stops
   * below the call before it, and when the mouse has gone on until the whole call has room in the free place above the
   * first one, it jumps there. The way back puts it behind the others again. */
  @Test
  void groupJumpsOverOtherCallsIntoFreeRoom() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_CALLS);
    Point2D first = press(editing, "bbbbbbb1");
    editing.dragTo(new Point2D.Double(first.getX(), first.getY() + 150));
    editing.endDrag();
    String roomMade = editing.source();
    Map<String, Integer> made = rowYsOfSource(editing);
    Point2D third = press(editing, "bbbbbbb3");
    int toFreeRoom = made.get("aaaaaaa5") - 70;
    List<String> inOrder = List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3", "aaaaaaa4", "aaaaaaa5", "aaaaaaa6");
    boolean hasJumped = false;
    for (int distance = 3; distance <= toFreeRoom; distance += 3) {
      editing.dragTo(new Point2D.Double(third.getX(), third.getY() - distance));
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      boolean isBehind = new ArrayList<>(now.keySet()).equals(inOrder);
      assertTrue(!hasJumped || !isBehind || distance == toFreeRoom, "back behind the others at " + distance);
      hasJumped |= !isBehind;
      if (isBehind) {
        assertTrue(now.get("aaaaaaa5") > now.get("aaaaaaa4"), "held below the call before it at " + distance);
      }
    }
    assertTrue(hasJumped, "the call has jumped");
    Map<String, Integer> jumped = rowYs(editing.model());
    assertEquals(List.of("aaaaaaa5", "aaaaaaa6", "aaaaaaa1"), new ArrayList<>(jumped.keySet()).subList(0, 3));
    assertTrue(jumped.get("aaaaaaa6") < jumped.get("aaaaaaa1"), "the call stands above the first one");
    assertEquals(made.get("aaaaaaa1"), jumped.get("aaaaaaa1"), "nothing else moved");
    assertEquals(made.get("aaaaaaa4"), jumped.get("aaaaaaa4"), "nothing else moved");

    editing.dragTo(new Point2D.Double(third.getX(), third.getY()));
    editing.endDrag();
    assertEquals(roomMade, editing.source());
  }

  /** The call does not jump where it would not have room: the free place above the first call is smaller than the call. */
  @Test
  void groupStaysHeldWhereTheRoomIsTooSmall() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(THREE_CALLS);
    Point2D first = press(editing, "bbbbbbb1");
    editing.dragTo(new Point2D.Double(first.getX(), first.getY() + 12));
    editing.endDrag();
    Map<String, Integer> made = rowYsOfSource(editing);
    Point2D third = press(editing, "bbbbbbb3");

    for (int distance = 3; distance <= made.get("aaaaaaa5") + 60; distance += 3) {
      editing.dragTo(new Point2D.Double(third.getX(), third.getY() - distance));
      Map<String, Integer> now = rowYs(editing.model());
      if (hasYs(now)) {
        assertEquals(List.of("aaaaaaa1", "aaaaaaa2", "aaaaaaa3", "aaaaaaa4", "aaaaaaa5", "aaaaaaa6"),
          new ArrayList<>(now.keySet()), "jumped at " + distance);
      }
    }
  }

  /** A bar with its messages on both sides of a fragment is never split by the fragment: dragged down it passes places
   * where one of its messages would be inside the fragment and the other behind it. There it stays where it was last put
   * at a place where it can be dropped, and does not jump back and forth; letting go there changes nothing. */
  @Test
  void staysAtTheLastAllowedPlaceWhereAFragmentWouldSplitIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL_AROUND_FRAGMENT);
    String before = editing.source();
    Point2D pressed = press(editing, "bbbbbbb1");
    double lastY = Double.NaN;
    int forbiddenSteps = 0;
    for (int distance = 2; distance <= 400; distance += 2) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
      FragmentModel_V001 fragment = editing.model().fragments().get(0);
      assertEquals(holds(fragment, "aaaaaaa1"), holds(fragment, "aaaaaaa3"), "split at " + distance);
      double y = editing.layout().messageAreas.stream().filter(a -> "aaaaaaa1".equals(a.message.id))
        .findFirst().orElseThrow().arrowY;
      if (editing.isDropForbidden()) {
        forbiddenSteps++;
        assertEquals(lastY, y, 0.5, "jumped in the forbidden zone at " + distance);
      }
      lastY = y;
    }
    assertTrue(forbiddenSteps > 0, "the path crosses a place where the fragment splits the bar");
    editing.cancelDrag();
    assertEquals(before, editing.source());
  }
}

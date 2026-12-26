package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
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

/** The drag of a lone message on the geometry, looked at in the middle of the drag, at every mouse position: the diagram is
 * settled, what stands above the message does not move, nothing moves up while the mouse goes down, and the way back gives
 * the start back. */
class SequenceMessageGeometryDragTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n"
    + "  message (aaaaaaa0) 33333333 -> 44444444 \"before\"\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) alt covers 11111111 22222222 {\n"
    + "    operand (00000001) \"x\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"in one\"\n    }\n"
    + "    operand (00000002) \"y\" {\n      message (aaaaaaa3) 22222222 -> 11111111 \"in two\"\n    }\n  }\n"
    + "  message (aaaaaaa4) 11111111 -> 22222222 \"after\"\n"
    + "  message (aaaaaaa5) 22222222 -> 11111111 \"last\"\n"
    + "}";

  /** "backorder" leaves the Shop to the right and stands 23 above "done", which leaves it to the left. */
  private static final String BACKORDER_ABOVE_DONE = "sequencediagram Order (04de91aa) {\n"
    + "  lifeline Customer (11111111) at(60)\n  lifeline Shop (22222222) at(280)\n"
    + "  lifeline Stock (33333333) at(500)\n"
    + "  message (a0000001) y=51 11111111 -> 22222222 \"place order\" arrives(15bd2f0b)\n"
    + "  message (a0000004) y=344 22222222 -> 33333333 \"backorder\" leaves(15bd2f0b) arrives(c44d93c8)\n"
    + "  return (a0000005) y=367 22222222 -> 11111111 \"done\" leaves(15bd2f0b)\n"
    + "  activation (15bd2f0b) 22222222 from a0000001 to a0000005\n"
    + "  activation (c44d93c8) 33333333 from a0000004 to a0000004\n}";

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

  private Point2D press(SequenceDiagramEditing editing, String id) {
    SequenceDiagramLayout layout = editing.layout();
    MessageArea area = layout.messageAreas.stream().filter(a -> id.equals(a.message.id)).findFirst().orElseThrow();
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    return pressed;
  }

  /** Drags in steps of 3 units from the press point to the distance, and checks at every position that the diagram is
   * settled and that nothing has moved which is still above the message in the order of the time: the scan of the mouse
   * path. */
  private void scan(String id, double distance) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramModel_V001 settledStart = new SequenceDiagramParser_V001().parse(SOURCE);
    settler.settle(settledStart);
    Map<String, Integer> start = rowYs(settledStart);
    Point2D pressed = press(editing, id);
    int startY = start.get(id);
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
        boolean isAbove = row.getValue() < startY - 1 && order.indexOf(row.getKey()) < order.indexOf(id);
        if (isAbove) {
          assertEquals(row.getValue(), now.get(row.getKey()), row.getKey() + " moved at step " + step);
        }
      }
    }
    assertTrue(written > steps / 3, "the message has moved at most positions");
    editing.endDrag();
    assertNotEquals(SOURCE, editing.source());
  }

  /** A message pulled down through the fragment and the messages below keeps the diagram settled at every position, and
   * nothing above it moves. */
  @Test
  void pathDownThroughTheFragment() throws SequenceDiagramParseException {
    scan("aaaaaaa1", 300);
  }

  /** The same upwards, from the bottom of the diagram. */
  @Test
  void pathUpThroughTheFragment() throws SequenceDiagramParseException {
    scan("aaaaaaa5", -300);
  }

  /** A message which is pulled down out of the last operand leaves the fragment only when it fits at the mouse with its
   * text: it is never below the mouse, and while the mouse goes on down no other row moves up. */
  @Test
  void leavesTheFragmentOnlyWhereItFits() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D pressed = press(editing, "aaaaaaa3");
    Map<String, Integer> previous = null;
    int moves = 0;
    for (int distance = 2; distance <= 240; distance += 2) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      moves++;
      assertTrue(now.get("aaaaaaa3") <= pressed.getY() + distance + 1, "below the mouse at " + distance);
      for (Map.Entry<String, Integer> row : now.entrySet()) {
        if (previous != null && !row.getKey().equals("aaaaaaa3")) {
          assertTrue(row.getValue() >= previous.get(row.getKey()), row.getKey() + " moved up at " + distance);
        }
      }
      previous = now;
    }
    assertTrue(moves > 20, "the message has moved");
  }

  /** A message pulled down towards a message which leaves the same lifeline to the other side is not stopped at the top of
   * the text of that one: their texts are over different stretches, so it may stand at the height of its arrow. */
  @Test
  void nextMessageToTheOtherSideOnlyCountsWithItsArrow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(BACKORDER_ABOVE_DONE);
    Point2D pressed = press(editing, "a0000004");

    editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + 20));

    Map<String, Integer> ys = rowYs(editing.model());
    assertEquals(364, ys.get("a0000004"));
    assertEquals(367, ys.get("a0000005"));
  }

  /** A message which is pulled up through the fragment crosses places where it can't be dropped (the header rows of the
   * operands): there it stays where it was last put at a place where it can, and does not jump back to its start and forth
   * again. */
  @Test
  void staysAtTheLastAllowedPlaceInAForbiddenZone() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    Point2D pressed = press(editing, "aaaaaaa4");
    double startY = pressed.getY();
    double lastY = startY;
    int forbiddenSteps = 0;
    for (int distance = 2; distance <= 330; distance += 2) {
      editing.dragTo(new Point2D.Double(pressed.getX(), startY - distance));
      double y = editing.layout().messageAreas.stream().filter(a -> "aaaaaaa4".equals(a.message.id))
        .findFirst().orElseThrow().arrowY;
      if (editing.isDropForbidden()) {
        forbiddenSteps++;
        assertEquals(lastY, y, 0.5, "jumped in the forbidden zone at " + distance);
      }
      lastY = y;
    }
    assertTrue(forbiddenSteps > 0, "the path crosses a forbidden zone");
  }

  /** Down and back to where it was gives the start back: nothing is written. */
  @Test
  void wayBackRestoresTheStart() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();
    Point2D pressed = press(editing, "aaaaaaa4");

    for (int distance : new int[] {20, 60, 120, 60, 20, 0}) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
    }
    editing.endDrag();

    assertEquals(before, editing.source());
  }
}

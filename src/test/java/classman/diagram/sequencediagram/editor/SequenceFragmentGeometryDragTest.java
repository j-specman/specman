package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceSettler;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The drag of a fragment by its pentagon on the geometry, looked at in the middle of the drag, at every mouse position:
 * the diagram is settled, the content keeps its distances to the box, what stands above does not move, and the way back
 * gives the start back. */
class SequenceFragmentGeometryDragTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final int STEP = 3;
  private static final String FLOW = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=250 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=150 \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"in\"\n    }\n  }\n"
    + "  message (aaaaaaa3) y=600 11111111 -> 22222222 \"last\"\n}";
  /** An empty fragment, a message under it and a second fragment with content behind that. */
  private static final String TWO_FRAGMENTS = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"top\"\n"
    + "  fragment (fffffff1) y=150 opt covers 11111111 22222222 33333333 {\n"
    + "    operand (00000001) height=100 {\n    }\n  }\n"
    + "  message (aaaaaaa4) y=300 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff2) y=350 alt covers 22222222 33333333 {\n"
    + "    operand (00000002) height=150 \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"in\"\n    }\n  }\n"
    + "  message (aaaaaaa3) y=600 11111111 -> 22222222 \"last\"\n}";
  private static final String NESTED = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=300 \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"above\"\n"
    + "      fragment (fffffff2) opt covers 22222222 33333333 {\n"
    + "        operand (00000002) \"y\" {\n          message (aaaaaaa3) 22222222 -> 33333333 \"inner\"\n        }\n"
    + "      }\n    }\n  }\n}";

  /** A fragment of the lifelines C and D with room beside, a message above it, one below, and a fragment of A and B. */
  private static final String JUMP_BESIDE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  lifeline D (44444444) at(700)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=100 group covers 33333333 44444444 {\n"
    + "    operand (00000001) height=250 {\n      message (aaaaaaa5) y=150 33333333 -> 44444444 \"side\"\n    }\n  }\n"
    + "  message (aaaaaaa2) y=450 11111111 -> 22222222 \"second\"\n"
    + "  fragment (fffffff2) y=500 alt covers 11111111 22222222 {\n"
    + "    operand (00000002) height=120 \"x\" {\n      message (aaaaaaa3) y=550 11111111 -> 22222222 \"in\"\n    }\n  }\n}";

  /** A nested fragment in a fragment which has room above it. */
  private static final String LEAVING = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=300 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=300 \"x\" {\n"
    + "      fragment (fffffff2) y=360 opt covers 22222222 33333333 {\n"
    + "        operand (00000002) {\n          message (aaaaaaa3) y=400 22222222 -> 33333333 \"inner\"\n        }\n"
    + "      }\n    }\n  }\n}";
  /** The first operand has free room below its message, the nested fragment stands in the second one. */
  private static final String TWO_OPERANDS_WITH_NESTED = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=100 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=300 \"x\" {\n      message (aaaaaaa2) y=160 22222222 -> 33333333 \"above\"\n    }\n"
    + "    operand (00000003) \"y\" {\n"
    + "      fragment (fffffff2) opt covers 22222222 33333333 {\n"
    + "        operand (00000002) {\n          message (aaaaaaa3) 22222222 -> 33333333 \"inner\"\n        }\n"
    + "      }\n      message (aaaaaaa4) 22222222 -> 33333333 \"tail\"\n    }\n  }\n}";
  /** The nested fragment with a message behind it in the same operand. */
  private static final String FOLLOWED = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(300)\n  lifeline C (33333333) at(500)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) alt covers 22222222 33333333 {\n"
    + "    operand (00000001) \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"above\"\n"
    + "      fragment (fffffff2) opt covers 22222222 33333333 {\n"
    + "        operand (00000002) \"y\" {\n          message (aaaaaaa3) 22222222 -> 33333333 \"inner\"\n        }\n"
    + "      }\n      message (aaaaaaa4) 22222222 -> 33333333 \"behind\"\n    }\n  }\n}";

  /** The bar of S with its call and return, and a fragment whose whole content hangs at that bar. */
  private static final String BAR_WITH_FRAGMENT = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline S (22222222) at(300)\n  lifeline T (33333333) at(500)\n"
    + "  lifeline U (44444444) at(700)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"order\" arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa3) y=90 22222222 -> 11111111 \"done\" leaves(bbbbbbb1)\n"
    + "  fragment (fffffff1) y=200 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=150 \"x\" {\n"
    + "      message (aaaaaaa2) y=250 22222222 -> 33333333 \"check\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "    }\n  }\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3 extend=250\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa2\n}";
  /** The same, but a message of other lifelines stands in the fragment, which does not hang at the bar. */
  private static final String BAR_WITH_PARTLY_HELD_FRAGMENT = BAR_WITH_FRAGMENT
    .replace("covers 22222222 33333333", "covers 22222222 33333333 44444444")
    .replace("    }\n  }\n  activation (bbbbbbb1)",
      "      message (aaaaaaa4) y=300 33333333 -> 44444444 \"side\"\n    }\n  }\n  activation (bbbbbbb1)");

  /** A message at the lifeline of a fragment, above it, with room above the message for the whole fragment. */
  private static final String MESSAGE_ABOVE_FRAGMENT = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline S (22222222) at(300)\n  lifeline T (33333333) at(500)\n"
    + "  message (aaaaaaa1) y=300 11111111 -> 22222222 \"first\"\n"
    + "  fragment (fffffff1) y=400 alt covers 22222222 33333333 {\n"
    + "    operand (00000001) height=100 \"x\" {\n      message (aaaaaaa2) y=450 22222222 -> 33333333 \"in\"\n    }\n  }\n}";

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

  private Map<String, Integer> settledStart(String source) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
    settler.settle(model);
    return rowYs(model);
  }

  private static boolean hasYs(Map<String, Integer> ys) {
    return ys.values().stream().allMatch(y -> y != null);
  }

  private static Point2D pentagonOf(SequenceDiagramEditing editing, String fragmentId) {
    FragmentArea area = editing.layout().fragmentAreas.stream().filter(a -> fragmentId.equals(a.fragment.id))
      .findFirst().orElseThrow();
    return new Point2D.Double(area.pentagon.getCenterX() + 5, area.pentagon.getCenterY());
  }

  private static void dragBy(SequenceDiagramEditing editing, Point2D pressed, double distance) {
    editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
  }

  /** Down through the room below and into the follower: at every position the diagram is settled, the content keeps its
   * distance to the box, the message above stays, and the way back gives the start back. */
  @Test
  void downIsSettledAtEveryPosition() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FLOW);
    Map<String, Integer> start = settledStart(FLOW);
    Point2D pressed = pentagonOf(editing, "fffffff1");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    int written = 0;
    for (int distance = STEP; distance <= 360; distance += STEP) {
      dragBy(editing, pressed, distance);
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      written++;
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      assertEquals(start.get("aaaaaaa1"), now.get("aaaaaaa1"), "message above at " + distance);
      assertEquals(start.get("aaaaaaa2") - start.get("fffffff1"), now.get("aaaaaaa2") - now.get("fffffff1"),
        "content distance at " + distance);
      assertTrue(now.get("aaaaaaa3") >= start.get("aaaaaaa3"), "the follower never moves up at " + distance);
    }
    assertTrue(written > 100 / STEP, "the fragment has moved at most positions");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(FLOW)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }

  /** Up: the box follows the mouse until the message above, then stops; it never jumps and nothing else moves. */
  @Test
  void upStopsAtTheMessageAboveWithoutJumping() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FLOW);
    Map<String, Integer> start = settledStart(FLOW);
    Point2D pressed = pentagonOf(editing, "fffffff1");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    int lastBox = start.get("fffffff1");
    boolean isStopped = false;
    for (int distance = STEP; distance <= 400; distance += STEP) {
      dragBy(editing, pressed, -distance);
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      assertTrue(now.get("fffffff1") <= lastBox, "the box never goes down while the mouse goes up, at " + distance);
      assertTrue(now.get("fffffff1") > now.get("aaaaaaa1"), "the box stays below the message above at " + distance);
      assertEquals(start.get("aaaaaaa1"), now.get("aaaaaaa1"), "message above at " + distance);
      assertEquals(start.get("aaaaaaa3"), now.get("aaaaaaa3"), "what follows stays at " + distance);
      isStopped = isStopped || now.get("fffffff1") == lastBox;
      lastBox = now.get("fffffff1");
    }
    assertTrue(isStopped, "the box has been stopped by the message above");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(FLOW)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }

  /** A nested fragment dragged down makes its operand and the fragment around it grow: it follows the mouse at every
   * position, also as the last one in its operand, and stays in its operand. */
  @Test
  void nestedFragmentMakesItsOperandGrow() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(NESTED);
    Map<String, Integer> start = settledStart(NESTED);
    double outerBottom = editing.layout().fragmentAreas.stream().filter(a -> "fffffff1".equals(a.fragment.id))
      .findFirst().orElseThrow().box.getMaxY();
    Point2D pressed = pentagonOf(editing, "fffffff2");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int distance = STEP; distance <= 400; distance += STEP) {
      dragBy(editing, pressed, distance);
      Map<String, Integer> now = rowYs(editing.model());
      assertTrue(hasYs(now), "settled rows at " + distance);
      assertEquals(start.get("fffffff2") + distance, now.get("fffffff2"), "the fragment follows the mouse at " + distance);
      FragmentArea outer = editing.layout().fragmentAreas.stream().filter(a -> "fffffff1".equals(a.fragment.id))
        .findFirst().orElseThrow();
      assertTrue(outer.box.getMaxY() >= outerBottom, "the outer fragment never shrinks at " + distance);
      assertEquals(2, editing.model().fragments().size());
      assertTrue(outer.operands.get(0).operand.events.stream().anyMatch(event -> "fffffff2".equals(event.id)),
        "the inner fragment stays in its operand at " + distance);
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
    }
    assertTrue(fragmentBottom(editing, "fffffff1") > outerBottom, "the outer fragment has grown");
    assertTrue(fragmentBottom(editing, "fffffff1") > fragmentBottom(editing, "fffffff2"),
      "the outer fragment still encloses the inner one");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(NESTED)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }


  /** A nested fragment which has a message behind it in its operand pushes that message down, and the operand and the
   * outer fragment grow with it: the fragment follows the mouse at every position, like the bottom edge does. */
  @Test
  void nestedFragmentPushesWhatFollowsItInItsOperand() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FOLLOWED);
    Map<String, Integer> start = settledStart(FOLLOWED);
    double outerBottom = fragmentBottom(editing, "fffffff1");
    Point2D pressed = pentagonOf(editing, "fffffff2");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int distance = STEP; distance <= 150; distance += STEP) {
      dragBy(editing, pressed, distance);
      Map<String, Integer> now = rowYs(editing.model());
      assertTrue(hasYs(now), "settled rows at " + distance);
      assertEquals(start.get("fffffff2") + distance, now.get("fffffff2"), "the fragment follows the mouse at " + distance);
      assertTrue(now.get("aaaaaaa4") >= start.get("aaaaaaa4"), "the follower never moves up at " + distance);
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
    }
    assertTrue(fragmentBottom(editing, "fffffff1") > outerBottom + 100, "the outer fragment has grown");
    assertTrue(rowYs(editing.model()).get("aaaaaaa4") > fragmentBottom(editing, "fffffff2"),
      "the follower is below the dragged fragment");
    assertTrue(editing.layout().fragmentAreas.stream().filter(a -> "fffffff1".equals(a.fragment.id)).findFirst()
      .orElseThrow().operands.get(0).operand.events.stream().anyMatch(event -> "fffffff2".equals(event.id)),
      "the inner fragment stays in its operand");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(FOLLOWED)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }

  /** A fragment which is pulled up jumps over the message above it when its box has room at the mouse, also when another
   * fragment stands at that height beside the place, as the two share no lifeline: nothing else moves. */
  @Test
  void fragmentJumpsUpBesideAnotherFragment() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(JUMP_BESIDE);
    Map<String, Integer> start = settledStart(JUMP_BESIDE);
    Point2D pressed = pentagonOf(editing, "fffffff2");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int distance = STEP; distance <= 300; distance += STEP) {
      dragBy(editing, pressed, -distance);
    }
    editing.endDrag();

    Map<String, Integer> now = rowYs(new SequenceDiagramParser_V001().parse(editing.source()));
    List<String> order = List.copyOf(now.keySet());
    assertTrue(order.indexOf("fffffff2") < order.indexOf("aaaaaaa2"), "the fragment is before the message now");
    assertEquals(start.get("fffffff2") - 300, now.get("fffffff2"), STEP, "the fragment is where the mouse is");
    assertEquals(start.get("fffffff1"), now.get("fffffff1"), "the fragment beside stays");
    assertEquals(start.get("aaaaaaa2"), now.get("aaaaaaa2"), "the message stays");
    assertEquals(start.get("aaaaaaa1"), now.get("aaaaaaa1"), "the message above stays");
  }

  /** Drags the fragment by its pentagon so that its top is at the y, in steps, and lets go.
   * @return the model parsed from the source afterwards */
  private SequenceDiagramModel_V001 dragTopTo(String source, String fragmentId, double topY)
    throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = dragWithoutLettingGo(source, fragmentId, topY);
    editing.endDrag();
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  /** Drags like {@link #dragTopTo} but keeps the mouse down.
   * @return the editing, whose model is what the canvas shows now */
  private SequenceDiagramEditing dragWithoutLettingGo(String source, String fragmentId, double topY)
    throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(source);
    FragmentArea area = editing.layout().fragmentAreas.stream().filter(a -> fragmentId.equals(a.fragment.id))
      .findFirst().orElseThrow();
    double distance = area.box.y - topY;
    Point2D pressed = pentagonOf(editing, fragmentId);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    for (int step = STEP; step < distance + STEP; step += STEP) {
      dragBy(editing, pressed, -Math.min(step, distance));
    }
    return editing;
  }

  private static FragmentModel_V001 fragmentOf(SequenceDiagramModel_V001 model, String id) {
    return model.fragments().stream().filter(fragment -> id.equals(fragment.id)).findFirst().orElseThrow();
  }

  /** A nested fragment which is pulled up out of the box of the fragment around it, to a place with room above that box,
   * leaves it: it stands at the top level then, before that fragment, and nothing else moves. */
  @Test
  void nestedFragmentLeavesTheFragmentAroundItUpwards() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 after = dragTopTo(LEAVING, "fffffff2", 150);

    assertTrue(after.elements.contains(fragmentOf(after, "fffffff2")), "the fragment is at the top level");
    assertTrue(after.elements.indexOf(fragmentOf(after, "fffffff2")) < after.elements.indexOf(fragmentOf(after, "fffffff1")),
      "it is before the fragment which it left");
    assertEquals(150, fragmentOf(after, "fffffff2").y, STEP);
    assertEquals(300, fragmentOf(after, "fffffff1").y, 1, "the fragment which it left stays");
    assertEquals(1, fragmentOf(after, "fffffff2").operands.get(0).events.size(), "its content went with it");
  }

  /** A nested fragment which is pulled up into the free room of the operand above its own takes that operand. */
  @Test
  void nestedFragmentChangesToTheOperandAbove() throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 after = dragTopTo(TWO_OPERANDS_WITH_NESTED, "fffffff2", 260);

    FragmentModel_V001 outer = fragmentOf(after, "fffffff1");
    assertTrue(outer.operands.get(0).events.contains(fragmentOf(after, "fffffff2")), "it is in the first operand now");
    assertTrue(!outer.operands.get(1).events.contains(fragmentOf(after, "fffffff2")), "the second operand has lost it");
    assertEquals(260, fragmentOf(after, "fffffff2").y, STEP);
  }

  /** Where the operand above has no free room for the box, the fragment stays in its operand: the operand would have to
   * grow, and push the message below the fragment around it. */
  @Test
  void nestedFragmentStaysWhereTheOperandAboveHasNoRoom() throws SequenceDiagramParseException {
    String tight = TWO_OPERANDS_WITH_NESTED.replace("operand (00000001) height=300 ", "operand (00000001) ");
    tight = tight.substring(0, tight.length() - 1) + "  message (aaaaaaa5) 11111111 -> 22222222 \"after\"\n}";

    SequenceDiagramModel_V001 after = dragTopTo(tight, "fffffff2", 120);

    FragmentModel_V001 outer = fragmentOf(after, "fffffff1");
    assertTrue(outer.operands.get(1).events.contains(fragmentOf(after, "fffffff2")), "it stays in its operand");
  }

  /** A fragment does not enter a fragment which doesn't cover all its lifelines: the box around it would have to grow. */
  @Test
  void nestedFragmentDoesNotEnterAFragmentWhichCoversTooLittle() throws SequenceDiagramParseException {
    String narrow = LEAVING.replace("y=360", "y=660").replace("(aaaaaaa3) y=400", "(aaaaaaa3) y=700")
      .replace("  fragment (fffffff1) y=300",
      "  fragment (fffffff0) y=100 alt covers 22222222 {\n    operand (00000009) height=150 {\n    }\n  }\n"
        + "  fragment (fffffff1) y=600");

    SequenceDiagramEditing editing = dragWithoutLettingGo(narrow, "fffffff2", 130);

    FragmentModel_V001 narrowFragment = fragmentOf(editing.model(), "fffffff0");
    assertTrue(narrowFragment.operands.get(0).events.isEmpty(), "the narrow fragment stays empty while the mouse is down");
    editing.cancelDrag();
  }

  private static double fragmentBottom(SequenceDiagramEditing editing, String fragmentId) {
    return editing.layout().fragmentAreas.stream().filter(a -> fragmentId.equals(a.fragment.id)).findFirst()
      .orElseThrow().box.getMaxY();
  }

  private Point2D pressOnBar(SequenceDiagramEditing editing, String barId) {
    ActivationArea area = editing.layout().activationAreas.stream().filter(a -> barId.equals(a.activation.id))
      .findFirst().orElseThrow();
    Point2D pressed = new Point2D.Double(area.bar.getCenterX(), area.bar.getMaxY() - 20);
    editing.selectAt(pressed);
    editing.startDrag(pressed, TOLERANCE);
    return pressed;
  }

  private static FragmentArea fragmentArea(SequenceDiagramEditing editing) {
    return editing.layout().fragmentAreas.get(0);
  }

  /** A bar dragged down whose messages are the whole content of a fragment takes the fragment along as a whole: the box
   * moves with its top and keeps its height, at every mouse position. */
  @Test
  void fragmentWhoseWholeContentMovesKeepsItsHeight() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(BAR_WITH_FRAGMENT);
    double topBefore = fragmentArea(editing).box.y;
    double heightBefore = fragmentArea(editing).box.height;
    Point2D pressed = pressOnBar(editing, "bbbbbbb1");
    for (int distance = STEP; distance <= 90; distance += STEP) {
      dragBy(editing, pressed, distance);
      assertEquals(heightBefore, fragmentArea(editing).box.height, 1, "height at " + distance);
      assertEquals(topBefore + distance, fragmentArea(editing).box.y, 1, "top at " + distance);
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
    }
    editing.cancelDrag();
  }

  /** If something in the fragment stays, the top stays, and the box does not grow: the message at the bar waits. */
  @Test
  void fragmentWithStayingContentKeepsItsTop() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(BAR_WITH_PARTLY_HELD_FRAGMENT);
    double topBefore = fragmentArea(editing).box.y;
    double heightBefore = fragmentArea(editing).box.height;
    Point2D pressed = pressOnBar(editing, "bbbbbbb1");
    dragBy(editing, pressed, 30);
    assertEquals(topBefore, fragmentArea(editing).box.y, 1, "the top stays");
    assertEquals(heightBefore, fragmentArea(editing).box.height, 1, "the box does not grow");
    editing.cancelDrag();
  }

  private static List<String> sourceOrder(SequenceDiagramEditing editing) {
    return List.copyOf(rowYs(editing.model()).keySet());
  }

  private Point2D pressOnBottom(SequenceDiagramEditing editing) {
    FragmentArea area = fragmentArea(editing);
    Point2D pressed = new Point2D.Double(area.box.getCenterX(), area.box.getMaxY());
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    return pressed;
  }

  /** The bottom edge dragged down through free room and over the follower: at every position the diagram is settled, the
   * box follows the mouse, the top stays, the follower moves only down, and the way back writes nothing. */
  @Test
  void bottomDownIsSettledAtEveryPosition() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FLOW);
    Map<String, Integer> start = settledStart(FLOW);
    double bottomBefore = fragmentArea(editing).box.getMaxY();
    Point2D pressed = pressOnBottom(editing);
    int lastFollower = start.get("aaaaaaa3");
    boolean isPushed = false;
    for (int distance = STEP; distance <= 500; distance += STEP) {
      dragBy(editing, pressed, distance);
      Map<String, Integer> now = rowYs(editing.model());
      assertTrue(hasYs(now), "every row has a y at " + distance);
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      assertEquals(bottomBefore + distance, fragmentArea(editing).box.getMaxY(), 1, "bottom at " + distance);
      assertEquals(start.get("fffffff1"), now.get("fffffff1"), "top at " + distance);
      assertEquals(start.get("aaaaaaa1"), now.get("aaaaaaa1"), "message above at " + distance);
      assertEquals(start.get("aaaaaaa2"), now.get("aaaaaaa2"), "content at " + distance);
      assertTrue(now.get("aaaaaaa3") >= lastFollower, "the follower never moves up at " + distance);
      isPushed = isPushed || now.get("aaaaaaa3") > start.get("aaaaaaa3");
      lastFollower = now.get("aaaaaaa3");
    }
    assertTrue(isPushed, "the follower has been pushed down");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(FLOW)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }

  /** The bottom edge dragged up: the box follows the mouse until the content stops it, nothing else moves. */
  @Test
  void bottomUpStopsAtTheContent() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FLOW);
    Map<String, Integer> start = settledStart(FLOW);
    double bottomBefore = fragmentArea(editing).box.getMaxY();
    Point2D pressed = pressOnBottom(editing);
    double lastBottom = bottomBefore;
    boolean isStopped = false;
    for (int distance = STEP; distance <= 300; distance += STEP) {
      dragBy(editing, pressed, -distance);
      Map<String, Integer> now = rowYs(editing.model());
      if (!hasYs(now)) {
        continue;
      }
      assertTrue(settler.isSettled(editing.model()), "settled at " + distance);
      double bottom = fragmentArea(editing).box.getMaxY();
      assertTrue(bottom <= lastBottom + 1, "the bottom never goes down while the mouse goes up, at " + distance);
      assertTrue(bottom > now.get("aaaaaaa2"), "the bottom stays below the content at " + distance);
      assertEquals(start.get("aaaaaaa3"), now.get("aaaaaaa3"), "what follows stays at " + distance);
      isStopped = isStopped || Math.abs(bottom - lastBottom) < 0.5;
      lastBottom = bottom;
    }
    assertTrue(isStopped, "the content has stopped the bottom");
    dragBy(editing, pressed, 0);
    assertEquals(rowYs(new SequenceDiagramParser_V001().parse(FLOW)), rowYs(editing.model()), "the way back");
    editing.cancelDrag();
  }

  /** An empty fragment which is moved down pushes what follows it, a message and the fragment behind it, like any fragment
   * pushes the messages: nothing in the way stops it, and the order and the distances below stay. */
  @Test
  void fragmentPushesTheFragmentBehindIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(TWO_FRAGMENTS);
    Map<String, Integer> start = settledStart(TWO_FRAGMENTS);
    Point2D pressed = pentagonOf(editing, "fffffff1");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);

    dragBy(editing, pressed, 300);

    Map<String, Integer> now = rowYs(editing.model());
    assertTrue(settler.isSettled(editing.model()), "settled");
    assertEquals(start.get("fffffff1") + 300, now.get("fffffff1"), "the fragment follows the mouse");
    assertEquals(start.get("aaaaaaa2") - start.get("fffffff2"), now.get("aaaaaaa2") - now.get("fffffff2"),
      "the content of the pushed fragment keeps its distance");
    assertTrue(now.get("fffffff2") > start.get("fffffff2") + 100, "the fragment behind it has been pushed");
    assertEquals(start.get("aaaaaaa3") + now.get("fffffff2") - start.get("fffffff2"), now.get("aaaaaaa3"),
      "everything behind moves by the same distance");
    assertEquals(List.of("aaaaaaa1", "fffffff1", "aaaaaaa4", "fffffff2", "aaaaaaa2", "aaaaaaa3"), sourceOrder(editing));
    editing.cancelDrag();
  }

  /** Up: the fragment stops below the message above it, and jumps in front of it as soon as the whole box has room at the
   * place of the mouse; the way back restores the start. */
  @Test
  void fragmentJumpsOverTheMessageAboveWhenThereIsRoom() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(MESSAGE_ABOVE_FRAGMENT);
    Point2D pressed = pentagonOf(editing, "fffffff1");
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    dragBy(editing, pressed, -60);
    assertEquals(List.of("aaaaaaa1", "fffffff1", "aaaaaaa2"), sourceOrder(editing), "held below the message");
    assertTrue(fragmentArea(editing).box.y > 300, "the box stays below the message");
    dragBy(editing, pressed, -330);
    assertEquals(List.of("fffffff1", "aaaaaaa2", "aaaaaaa1"), sourceOrder(editing), "jumped in front of the message");
    assertEquals(300, rowYs(editing.model()).get("aaaaaaa1"), "the message did not move");
    assertTrue(fragmentArea(editing).box.getMaxY() < 300, "the box is above the message");
    assertTrue(settler.isSettled(editing.model()), "settled");
    double jumpedTop = fragmentArea(editing).box.y;
    dragBy(editing, pressed, -700);
    assertEquals(List.of("fffffff1", "aaaaaaa2", "aaaaaaa1"), sourceOrder(editing), "still in front of the message");
    assertEquals(jumpedTop, fragmentArea(editing).box.y, 1, "stays where the last jump put it");
    dragBy(editing, pressed, -200);
    assertEquals(List.of("fffffff1", "aaaaaaa2", "aaaaaaa1"), sourceOrder(editing), "no fall back on the way down");
    assertTrue(fragmentArea(editing).box.getMaxY() < 300, "still above the message where there is no room below");
    dragBy(editing, pressed, 0);
    assertEquals(List.of("aaaaaaa1", "fffffff1", "aaaaaaa2"), sourceOrder(editing), "the way back");
    editing.cancelDrag();
  }
}

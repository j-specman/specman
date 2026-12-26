package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.OperandArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A message which is dragged across the border of a fragment, or the line between two operands, goes into the operand
 * which its y is in, or out to the top level (rule 19 of the editor specification). */
class SequenceFragmentCrossingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n";
  private static final String ALT = "  fragment (fffffff1) alt covers 11111111 22222222 {\n"
    + "    operand (00000001) \"x\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n    }\n"
    + "    operand (00000002) \"y\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"two\"\n    }\n  }\n";
  private static final String BEFORE = "  message (aaaaaaa0) 33333333 -> 44444444 \"before\"\n";
  private static final String AFTER = "  message (aaaaaaa3) 33333333 -> 44444444 \"after\"\n";
  private static final String LATE = "  message (aaaaaaa4) 11111111 -> 22222222 \"late\"\n";
  private static final String FRAGMENT_BETWEEN = "sequencediagram {\n" + LIFELINES + BEFORE + ALT + AFTER + "}";
  private static final String LATE_AFTER_FRAGMENT = "sequencediagram {\n" + LIFELINES + BEFORE + ALT + LATE + "}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramModel_V001 parsed(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed(editing));
  }

  private static MessageArea message(SequenceDiagramLayout layout, String id) {
    return layout.messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  /** Presses on the arrow of the message and drags it in steps to the y, which is the y of the arrow it is to get. */
  private void dragTo(SequenceDiagramEditing editing, String id, double targetY) throws SequenceDiagramParseException {
    MessageArea area = message(layoutOf(editing), id);
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);
    int steps = 12;
    for (int step = 1; step <= steps; step++) {
      double y = pressed.getY() + (targetY - pressed.getY()) * step / steps;
      editing.dragTo(new Point2D.Double(pressed.getX(), y));
    }
  }

  private static List<String> textsOf(List<? extends Object> events) {
    return events.stream().map(event -> ((MessageModel_V001) event).text).toList();
  }

  private static FragmentModel_V001 fragmentOf(SequenceDiagramModel_V001 model) {
    return (FragmentModel_V001) model.elements.stream().filter(FragmentModel_V001.class::isInstance).findFirst()
      .orElseThrow();
  }

  /** A message which is pulled down inside its operand makes it no bigger: it waits higher while the mouse is still in the
   * box, and the operand goes on to be as high as it was. */
  @Test
  void operandDoesNotGrowWhileTheMouseIsInIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa2", before.operands.get(1).box.getMaxY() - 3);
    editing.endDrag();

    FragmentModel_V001 fragment = fragmentOf(parsed(editing));
    assertEquals(List.of("two"), textsOf(fragment.operands.get(1).events));
    assertEquals(before.box.height, layoutOf(editing).fragmentAreas.get(0).box.height, 1);
  }

  /** The same in the first operand: the message stays in it, and the line between the operands stays where it was. */
  @Test
  void lineBetweenOperandsStaysWhileTheMouseIsAboveIt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa1", before.operands.get(0).box.getMaxY() - 3);
    editing.endDrag();

    FragmentModel_V001 fragment = fragmentOf(parsed(editing));
    assertEquals(List.of("one"), textsOf(fragment.operands.get(0).events));
    assertEquals(before.operands.get(1).box.y, layoutOf(editing).fragmentAreas.get(0).operands.get(1).box.y, 1);
  }

  /** A message behind a fragment, pulled up above the fragment, goes before it: both are in the same list, and the order
   * of the source is what the picture shows. */
  @Test
  void upAcrossTheWholeFragment() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LATE_AFTER_FRAGMENT);
    FragmentArea fragment = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa4", fragment.box.y - 8);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    List<String> order = parsed(editing).elements.stream()
      .map(e -> e instanceof MessageModel_V001 m ? m.text : e instanceof FragmentModel_V001 ? "fragment" : "?").toList();
    assertEquals(List.of("before", "late", "fragment"), order.stream().filter(e -> !e.equals("?")).toList());
  }

  /** And a message before a fragment, pulled down behind it, goes behind it. */
  @Test
  void downAcrossTheWholeFragment() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LATE_AFTER_FRAGMENT);
    FragmentArea fragment = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa0", fragment.box.getMaxY() + 8);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    List<String> order = parsed(editing).elements.stream()
      .map(e -> e instanceof MessageModel_V001 m ? m.text : e instanceof FragmentModel_V001 ? "fragment" : "?").toList();
    assertEquals(List.of("fragment", "before", "late"), order.stream().filter(e -> !e.equals("?")).toList());
  }

  /** Dragged far enough below the bottom of its fragment that it fits there with its text, the last message of the last
   * operand ends up behind the fragment in the top level, and the fragment keeps its height. */
  @Test
  void outOfTheFragmentDownwards() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa2", before.box.getMaxY() + 60);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertEquals(List.of(), fragmentOf(model).operands.get(1).events);
    assertTrue(textsOf(model.messages()).containsAll(List.of("before", "one", "two", "after")));
    assertTrue(model.elements.stream().anyMatch(e -> e instanceof MessageModel_V001 m && "two".equals(m.text)));
    FragmentArea after = layoutOf(editing).fragmentAreas.get(0);
    assertEquals(before.box.height, after.box.height, 1);
    assertEquals(1, host.reportedCount());
  }

  /** Dragged above the top of its fragment, the first message of the first operand ends up before the fragment. */
  @Test
  void outOfTheFragmentUpwards() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa1", before.box.y - 6);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertEquals(List.of(), fragmentOf(model).operands.get(0).events);
    int fragmentIndex = model.elements.indexOf(fragmentOf(model));
    assertTrue(model.elements.subList(0, fragmentIndex).stream()
      .anyMatch(e -> e instanceof MessageModel_V001 m && "one".equals(m.text)));
    assertEquals(before.box.height, layoutOf(editing).fragmentAreas.get(0).box.height, 1);
  }

  /** The line between two operands is a border like the edge of the fragment: dragged below the bottom of the first
   * operand, the message is in the second. */
  @Test
  void betweenTwoOperands() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    FragmentArea fragment = layoutOf(editing).fragmentAreas.get(0);
    OperandArea second = fragment.operands.get(1);

    dragTo(editing, "aaaaaaa1", second.box.getMaxY() - 4);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    FragmentModel_V001 model = fragmentOf(parsed(editing));
    assertEquals(List.of(), model.operands.get(0).events);
    assertEquals(2, model.operands.get(1).events.size());
    assertTrue(textsOf(model.operands.get(1).events).containsAll(List.of("one", "two")));
  }

  /** A call whose bar holds all the messages of a fragment takes the fragment along when it is dragged down: the messages stay
   * in their operands, nothing is forbidden on the way, and the call goes down without a jump. */
  @Test
  void callCarriesTheWholeFragment() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
      + "  lifeline C (33333333) at(380)\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"place order\" arrives(bbbbbbb1)\n"
      + "  fragment (fffffff1) alt covers 22222222 33333333 {\n"
      + "    operand (00000001) \"x\" {\n      message (aaaaaaa2) 22222222 -> 33333333 \"check\" leaves(bbbbbbb1)\n    }\n"
      + "    operand (00000002) \"y\" {\n      message (aaaaaaa3) 22222222 -> 33333333 \"backorder\" leaves(bbbbbbb1)\n"
      + "    }\n  }\n"
      + "  return (aaaaaaa4) 22222222 -> 11111111 \"done\" leaves(bbbbbbb1)\n"
      + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa4\n}";
    SequenceDiagramEditing editing = editingOf(source);
    MessageArea area = message(layoutOf(editing), "aaaaaaa1");
    Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
    editing.selectAt(pressed, TOLERANCE);
    editing.startDrag(pressed, TOLERANCE);

    for (int distance = 5; distance <= 150; distance += 5) {
      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() + distance));
      assertFalse(editing.isDropForbidden(), "forbidden at " + distance);
    }
    editing.endDrag();

    FragmentModel_V001 fragment = fragmentOf(parsed(editing));
    assertEquals(List.of("check"), textsOf(fragment.operands.get(0).events));
    assertEquals(List.of("backorder"), textsOf(fragment.operands.get(1).events));
    assertTrue(message(layoutOf(editing), "aaaaaaa1").arrowY > area.arrowY + 100);
  }

  /** The header row of an operand takes no message: the user is told while the mouse is there, and letting go changes
   * nothing. */
  @Test
  void headerRowIsForbidden() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    String before = editing.source();
    OperandArea second = layoutOf(editing).fragmentAreas.get(0).operands.get(1);

    dragTo(editing, "aaaaaaa1", second.box.y + 3);

    assertTrue(editing.isDropForbidden());
    editing.endDrag();
    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** A message can be dragged into a fragment which covers both of its lifelines. */
  @Test
  void intoTheFragment() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LATE_AFTER_FRAGMENT);
    OperandArea second = layoutOf(editing).fragmentAreas.get(0).operands.get(1);

    dragTo(editing, "aaaaaaa4", second.box.getMaxY() - 4);
    assertFalse(editing.isDropForbidden());
    editing.endDrag();

    FragmentModel_V001 model = fragmentOf(parsed(editing));
    assertEquals(List.of("two", "late"), textsOf(model.operands.get(1).events));
  }

  /** A message which does not reach under the box of a fragment goes on beside it at the height of the mouse, also at the
   * height of the operands: it is not taken in, and nothing is forbidden. */
  @Test
  void besideAFragmentWhichDoesNotCoverItsLifelines() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(FRAGMENT_BETWEEN);
    OperandArea second = layoutOf(editing).fragmentAreas.get(0).operands.get(1);

    dragTo(editing, "aaaaaaa3", second.box.getMaxY() - 4);

    assertFalse(editing.isDropForbidden());
    editing.endDrag();
    FragmentModel_V001 fragment = fragmentOf(parsed(editing));
    assertEquals(List.of("two"), textsOf(fragment.operands.get(1).events));
    assertEquals(second.box.getMaxY() - 4, message(layoutOf(editing), "aaaaaaa3").arrowY, 1);
  }

  private static final String LONE_MESSAGE = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa0) y=100 33333333 -> 44444444 \"before\"\n"
    + "  fragment (fffffff1) y=300 opt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=200 {\n      message (aaaaaaa1) y=350 11111111 -> 22222222 \"only\"\n    }\n  }\n"
    + "  message (aaaaaaa3) y=800 33333333 -> 44444444 \"after\"\n}";

  /** The only message of a fragment is pulled out of it downwards: it does not take the fragment along, the box stays as
   * it was, and so does what follows. */
  @Test
  void loneMessageLeavesDownwards() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LONE_MESSAGE);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa1", before.box.getMaxY() + 80);
    editing.endDrag();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertTrue(fragmentOf(model).operands.get(0).events.isEmpty());
    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(before.box, after.fragmentAreas.get(0).box);
    assertEquals(800, message(after, "aaaaaaa3").arrowY, 1);
    assertTrue(message(after, "aaaaaaa1").arrowY > before.box.getMaxY());
  }

  /** The only message of a fragment is pulled out of it upwards. */
  @Test
  void loneMessageLeavesUpwards() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LONE_MESSAGE);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa1", before.box.y - 60);
    editing.endDrag();

    SequenceDiagramModel_V001 model = parsed(editing);
    assertTrue(fragmentOf(model).operands.get(0).events.isEmpty());
    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(before.box.y, after.fragmentAreas.get(0).box.y, 1);
    assertEquals(before.box.height, after.fragmentAreas.get(0).box.height, 1);
    assertTrue(message(after, "aaaaaaa1").arrowY < before.box.y);
  }

  /** The only message, pulled down inside the fragment, stays in it and does not make the box bigger. */
  @Test
  void loneMessageStaysWhileTheMouseIsInTheBox() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LONE_MESSAGE);
    FragmentArea before = layoutOf(editing).fragmentAreas.get(0);

    dragTo(editing, "aaaaaaa1", before.box.getMaxY() - 30);
    editing.endDrag();

    assertEquals(List.of("only"), textsOf(fragmentOf(parsed(editing)).operands.get(0).events));
    assertEquals(before.box.height, layoutOf(editing).fragmentAreas.get(0).box.height, 1);
  }
}

package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A message drawn inside of a fragment goes into its operand, and the sides of the box are a barrier (rule 18 of the
 * editor specification). */
class SequenceMessageInFragmentTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double A = 100;
  private static final double B = 240;
  private static final double C = 380;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n";
  private static final String TWO_OPERANDS = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=160 \"x\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n    }\n"
    + "    operand (00000002) \"y\" {\n      message (aaaaaaa2) 11111111 -> 22222222 \"two\"\n    }\n  }\n"
    + "  message (aaaaaaa3) 33333333 -> 44444444 \"after\"\n}";
  private static final String NESTED = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) alt covers 11111111 22222222 33333333 {\n"
    + "    operand (00000001) \"outer\" {\n"
    + "      fragment (fffffff2) opt covers 11111111 22222222 {\n"
    + "        operand (00000002) height=160 \"inner\" {\n"
    + "          message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n        }\n      }\n    }\n  }\n}";

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static SequenceDiagramModel_V001 parsed(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static SequenceDiagramLayout layoutOf(String source) throws SequenceDiagramParseException {
    return new RecordingSequenceEditorHost(source).renderer().laidOut(parsed(source));
  }

  private static SequenceDiagramEditing editingOn(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
  }

  private static void draw(SequenceDiagramEditing editing, Point2D from, Point2D to) {
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(from, 4);
    editing.dragTo(to);
    editing.endDrag();
  }

  private static List<String> textsOfOperand(SequenceDiagramEditing editing, int fragmentIndex, int operandIndex)
    throws SequenceDiagramParseException {
    FragmentModel_V001 fragment = (FragmentModel_V001) parsed(editing.source()).elements.stream()
      .filter(FragmentModel_V001.class::isInstance).toList().get(fragmentIndex);
    return fragment.operands.get(operandIndex).events.stream()
      .map(event -> ((MessageModel_V001) event).text).toList();
  }

  /** A press below the last message of an operand puts the new message behind it, inside of that operand. */
  @Test
  void messageBehindTheLastOfAnOperand() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);

    draw(editing, at(A, fragment.operands.get(0).box.getMaxY() - 8), at(B, 0));
    editing.completeMessage("new");

    assertEquals(List.of("one", "new"), textsOfOperand(editing, 0, 0));
    assertEquals(List.of("two"), textsOfOperand(editing, 0, 1));
  }

  /** A press above the first message of an operand puts the new message before it. */
  @Test
  void messageBeforeTheFirstOfAnOperand() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);

    draw(editing, at(A, fragment.operands.get(1).contentTop + 3), at(B, 0));
    editing.completeMessage("new");

    assertEquals(List.of("one"), textsOfOperand(editing, 0, 0));
    assertEquals(List.of("new", "two"), textsOfOperand(editing, 0, 1));
  }

  /** A message which doesn't fit into the height of its operand makes the fragment taller, and what is below moves down by
   * as much. */
  @Test
  void fragmentGrowsAndWhatIsBelowFollows() throws Exception {
    assertFragmentGrowsAndFollowerKeepsItsDistance(TWO_OPERANDS);
  }

  /** The same for a message below the fragment which has a y: it doesn't come closer to the box than it was. */
  @Test
  void followerWithYKeepsItsDistance() throws Exception {
    double followerY = layoutOf(TWO_OPERANDS).messageAreas.get(2).arrowY;

    assertFragmentGrowsAndFollowerKeepsItsDistance(
      TWO_OPERANDS.replace("message (aaaaaaa3)", "message (aaaaaaa3) y=" + (int) Math.ceil(followerY)));
  }

  private void assertFragmentGrowsAndFollowerKeepsItsDistance(String source) throws Exception {
    SequenceDiagramLayout before = layoutOf(source);
    FragmentArea fragment = before.fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(source);

    draw(editing, at(A, fragment.operands.get(1).box.getMaxY() - 2), at(B, 0));
    editing.completeMessage("new");

    SequenceDiagramLayout after = layoutOf(editing.source());
    double grown = after.fragmentAreas.get(0).box.getMaxY() - fragment.box.getMaxY();
    double moved = after.messageAreas.get(after.messageAreas.size() - 1).arrowY
      - before.messageAreas.get(before.messageAreas.size() - 1).arrowY;
    assertTrue(grown > 0, "the fragment didn't grow");
    assertEquals(grown, moved, 1);
  }

  /** Whatever place at the top of the operands is pressed, with parts of a pixel: the message is either not started or it
   * is put into the operand, never lost. */
  @Test
  void pressAtTheEdgeOfTheHeaderRowIsNeverLost() throws Exception {
    double contentTop = layoutOf(TWO_OPERANDS).fragmentAreas.get(0).operands.get(1).contentTop;

    for (double y = contentTop - 1; y <= contentTop + 1; y += 0.1) {
      SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);
      draw(editing, at(A, y), at(B, 0));
      if (editing.hasPendingMessage()) {
        editing.completeMessage("new");
        assertEquals(2, textsOfOperand(editing, 0, 1).size(), "lost at y=" + y);
      }
    }
  }

  /** In the header row of an operand, with the pentagon and the guard, and on the line between two operands, no message
   * starts. */
  @Test
  void noMessageInTheHeaderRow() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);

    draw(editing, at(A, fragment.operands.get(0).box.y + 3), at(B, 0));
    assertFalse(editing.hasPendingMessage());
    draw(editing, at(A, fragment.operands.get(1).box.y), at(B, 0));
    assertFalse(editing.hasPendingMessage());
  }

  /** At a lifeline which the fragment doesn't cover, a press at the height of the fragment draws a message beside the box:
   * it stays out of the operands, at the height where it was pressed, and the box doesn't move. */
  @Test
  void messageBesideTheBoxStaysOutsideOfIt() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);
    double y = fragment.operands.get(0).box.getMaxY() - 8;

    draw(editing, at(C, y), at(520, 0));

    assertTrue(editing.hasPendingMessage());
    editing.completeMessage("beside");
    assertEquals(List.of("one"), textsOfOperand(editing, 0, 0));
    assertEquals(List.of("two"), textsOfOperand(editing, 0, 1));
    SequenceDiagramLayout layout = layoutOf(editing.source());
    assertEquals(fragment.box.y, layout.fragmentAreas.get(0).box.y, 0.001);
    assertEquals(fragment.box.height, layout.fragmentAreas.get(0).box.height, 0.001);
    assertEquals(Math.round(y), layout.messageAreas.stream().filter(area -> "beside".equals(area.message.text))
      .findFirst().orElseThrow().arrowY, 0.001);
  }

  /** The line of a message beside the box doesn't go into it: it stops a gap before the side, and a drop at a lifeline
   * which the box covers makes no message. */
  @Test
  void lineBesideTheBoxStopsBeforeIt() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);
    double y = fragment.operands.get(0).box.getMaxY() - 8;

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(at(C, y), 4);
    editing.dragTo(at(B, y));

    assertEquals(fragment.box.getMaxX() + FragmentArea.TOP_GAP, editing.selectionMarks().connectionLine.getX2(), 0.001);
    editing.endDrag();
    assertFalse(editing.hasPendingMessage());
  }


  /** The side of the box is a barrier: a line from inside doesn't end at a lifeline outside. */
  @Test
  void lineStopsAtTheSideOfTheBox() throws Exception {
    FragmentArea fragment = layoutOf(TWO_OPERANDS).fragmentAreas.get(0);
    SequenceDiagramEditing editing = editingOn(TWO_OPERANDS);
    double y = fragment.operands.get(0).box.getMaxY() - 8;

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(at(A, y), 4);
    editing.dragTo(at(C, y));

    assertEquals(fragment.box.getMaxX(), editing.selectionMarks().connectionLine.getX2(), 0.001);
    editing.endDrag();
    assertFalse(editing.hasPendingMessage());
  }

  /** In a fragment inside of an operand, the message goes into the innermost operand, and the barrier is the box of the
   * inner fragment. */
  @Test
  void innermostFragmentCounts() throws Exception {
    List<FragmentArea> fragments = layoutOf(NESTED).fragmentAreas;
    FragmentArea innerArea = fragments.stream()
      .filter(area -> area.fragment.operator == FragmentOperator_V001.OPT).findFirst().orElseThrow();
    double y = innerArea.operands.get(0).box.getMaxY() - 8;
    SequenceDiagramEditing inner = editingOn(NESTED);
    SequenceDiagramEditing beside = editingOn(NESTED);

    draw(inner, at(A, y), at(B, 0));
    inner.completeMessage("new");
    draw(beside, at(C, y), at(B, 0));

    FragmentModel_V001 outer = (FragmentModel_V001) parsed(inner.source()).elements.stream()
      .filter(FragmentModel_V001.class::isInstance).findFirst().orElseThrow();
    FragmentModel_V001 innerFragment = (FragmentModel_V001) outer.operands.get(0).events.get(0);
    assertEquals(1, outer.operands.get(0).events.size());
    assertEquals(2, innerFragment.operands.get(0).events.size());
    assertFalse(beside.hasPendingMessage());
  }
}

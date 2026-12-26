package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The handles at the ends of a selected message and what dragging one shows (rule 12 of the editor PDF); nothing is
 * written yet. */
class SequenceMessageEndHangingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  lifeline C (33333333) at(700)\n  lifeline D (44444444) at(1000)\n";
  private static final String SOURCE = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa0) 11111111 -> 44444444 \"first\" arrives(bbbbbbb0)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  async (aaaaaaa2) 22222222 -> 33333333 \"work\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  message (aaaaaaa3) 22222222 -> 22222222 \"self\" leaves(bbbbbbb1) arrives(bbbbbbb3)\n"
    + "  return (aaaaaaa4) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb0) 44444444 from aaaaaaa0 to aaaaaaa0 extend=300\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa4\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa2\n"
    + "  activation (bbbbbbb3) 22222222 from aaaaaaa3 to aaaaaaa3\n}";
  private static final String NESTED_CALL = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa0) 11111111 -> 44444444 \"first\" arrives(bbbbbbb0)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  activation (bbbbbbb0) 44444444 from aaaaaaa0 to aaaaaaa0 extend=300\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa1\n}";
  private static final String IN_FRAGMENT = "sequencediagram {\n" + LIFELINES
    + "  fragment (fffffff1) alt covers 11111111 22222222 {\n"
    + "    operand (00000001) height=160 \"x\" {\n      message (aaaaaaa1) 11111111 -> 22222222 \"one\"\n    }\n  }\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private MessageArea messageArea(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    return layoutOf(editing).messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  private LifelineArea lifelineArea(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    return layoutOf(editing).lifelineAreas.stream().filter(area -> id.equals(area.lifeline.id)).findFirst().orElseThrow();
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  /** Selects the message by pressing its arrow in the middle. */
  private void select(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    MessageArea area = messageArea(editing, id);
    editing.selectAt(at((area.fromX + area.toX) / 2, area.arrowY), TOLERANCE);
  }

  /** Selects the message and presses its handle at the end (false: start), then drags to the x, at the y of the arrow. */
  private void dragEnd(SequenceDiagramEditing editing, String id, boolean atStart, double x)
      throws SequenceDiagramParseException {
    select(editing, id);
    MessageArea area = messageArea(editing, id);
    Point2D handle = at(atStart ? area.fromX : area.toX, area.arrowY);
    editing.selectAt(handle, TOLERANCE);
    editing.startDrag(handle, TOLERANCE);
    editing.dragTo(at(x, area.arrowY + 3));
  }

  /** A selected asynchronous message has a handle at the start and one at the end of its arrow, where it meets its bars. */
  @Test
  void selectedMessageHasTwoHandles() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    select(editing, "aaaaaaa2");

    MessageArea area = messageArea(editing, "aaaaaaa2");
    SelectionMarks marks = editing.selectionMarks();
    assertEquals(2, marks.handles.size());
    assertEquals(area.fromX, marks.handles.get(0).getX(), 0.01);
    assertEquals(area.toX, marks.handles.get(1).getX(), 0.01);
    assertEquals(area.arrowY, marks.handles.get(1).getY(), 0.01);
  }

  /** The end at a bar which the message starts has no handle while other messages are at that bar: the call "call"
   * starts the bar of B, where three more messages hang. */
  @Test
  void startedBarWithOtherMessagesHasNoHandle() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    select(editing, "aaaaaaa1");

    SelectionMarks marks = editing.selectionMarks();
    assertEquals(1, marks.handles.size());
    assertEquals(messageArea(editing, "aaaaaaa1").fromX, marks.handles.get(0).getX(), 0.01);
  }

  /** A self message and a return have none: the first can't leave its bar, the end of the second is fixed. */
  @Test
  void selfMessageAndReturnHaveNoHandles() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    select(editing, "aaaaaaa3");
    assertTrue(editing.selectionMarks().handles.isEmpty());
    select(editing, "aaaaaaa4");
    assertTrue(editing.selectionMarks().handles.isEmpty());
  }

  /** A press on a handle keeps the message selected, though a bar stands there. */
  @Test
  void pressOnHandleKeepsTheMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    select(editing, "aaaaaaa2");
    MessageArea area = messageArea(editing, "aaaaaaa2");

    editing.selectAt(at(area.toX, area.arrowY), TOLERANCE);

    assertEquals("aaaaaaa2", editing.selectedMessage().id);
    assertNull(editing.selectedActivation());
  }

  /** Dragged over a lifeline with no bar there, the end shows the head of that lifeline and a dashed new bar; the line
   * runs to the mouse. */
  @Test
  void barlessLifelineShowsDashedBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    dragEnd(editing, "aaaaaaa2", false, 100);

    SelectionMarks marks = editing.selectionMarks();
    assertEquals(1, marks.frames.size());
    assertEquals(lifelineArea(editing, "11111111").head, marks.frames.get(0));
    assertEquals(1, marks.placeholders.size());
    assertEquals(100, marks.connectionLine.getX2(), 0.01);
    assertEquals(messageArea(editing, "aaaaaaa2").fromX, marks.connectionLine.getX1(), 0.01);
  }

  /** While the end is dragged over a lifeline it can be hung at, the drop is tried to tell the user: it would work, and the
   * trial leaves the diagram as it was, so the real drop afterwards still hangs the end. */
  @Test
  void trialOfTheDropLeavesDiagramUntouched() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();
    dragEnd(editing, "aaaaaaa2", false, 100);

    assertFalse(editing.isDropForbidden());
    assertFalse(editing.isDropForbidden());
    assertEquals(before, editing.source());

    editing.endDrag();
    assertEquals(1, host.reportedCount());
  }

  /** Where a bar runs at the y, it is framed, for an asynchronous message. */
  @Test
  void runningBarIsFramed() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    dragEnd(editing, "aaaaaaa2", false, 1000);

    SelectionMarks marks = editing.selectionMarks();
    assertEquals(2, marks.frames.size());
    ActivationArea bar = layoutOf(editing).activationAreas.stream()
      .filter(area -> "bbbbbbb0".equals(area.activation.id)).findFirst().orElseThrow();
    assertEquals(bar.bar, marks.frames.get(1));
    assertTrue(marks.placeholders.isEmpty());
  }

  /** A call which would end at a running bar starts a nested one there: dashed, not framed (rule 4). */
  @Test
  void callOverRunningBarShowsNestedBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(NESTED_CALL);
    dragEnd(editing, "aaaaaaa1", false, 1000);

    SelectionMarks marks = editing.selectionMarks();
    assertEquals(1, marks.frames.size());
    assertEquals(1, marks.placeholders.size());
    assertTrue(marks.placeholders.get(0).getCenterX() > lifelineArea(editing, "44444444").centerX());
  }

  /** Over its own lifeline or the one at the other end nothing is shown: both would change nothing or make a self
   * message. */
  @Test
  void ownAndOtherLifelineAreNoTargets() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    dragEnd(editing, "aaaaaaa2", false, 700);
    assertTrue(editing.selectionMarks().frames.isEmpty());
    dragEnd(editing, "aaaaaaa2", false, 400);
    assertTrue(editing.selectionMarks().frames.isEmpty());
  }

  /** Letting go where no lifeline is changes nothing and reports nothing. */
  @Test
  void releaseAwayFromLifelinesChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    String before = editing.source();
    dragEnd(editing, "aaaaaaa2", false, 550);

    editing.endDrag();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
    assertNotNull(editing.selectedMessage());
  }

  /** The side of the fragment stops the line, and a lifeline beyond it is no target (rule 18). */
  @Test
  void fragmentSideStopsTheLine() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(IN_FRAGMENT);
    dragEnd(editing, "aaaaaaa1", false, 700);

    SelectionMarks marks = editing.selectionMarks();
    assertTrue(marks.frames.isEmpty());
    assertTrue(marks.connectionLine.getX2() < 700);
  }
}

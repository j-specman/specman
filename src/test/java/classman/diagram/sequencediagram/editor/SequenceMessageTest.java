package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static classman.diagram.common.render.DiagramStyle.SELECTED_LINE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceMessageTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final Point2D ON_A = new Point2D.Double(100, 5);
  private static final Point2D ON_B = new Point2D.Double(240, 5);
  private static final Point2D ON_C = new Point2D.Double(380, 5);
  private static final Point2D ON_NOTHING = new Point2D.Double(900, 400);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private static SequenceDiagramModel_V001 parsed(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(THREE_LIFELINES, host);
  }

  /** Arms the tool for the kind, and draws from one point to the other. */
  private static void draw(SequenceDiagramEditing editing, MessageKind_V001 kind, Point2D from, Point2D to) {
    editing.toggleMessageTool(kind);
    drag(editing, from, to);
  }

  /** While the message is drawn, the canvas gets its line and a frame around the lifeline it would end at. */
  @Test
  void marksWhileDrawing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(ON_A, 4);

    editing.dragTo(ON_B);

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getCenterX(), 0.001);
  }

  /** A message drawn from one lifeline to another is added at the end with the text, as one operation. */
  @Test
  void drawnMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B);

    assertTrue(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());

    editing.completeMessage("again");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(MessageKind_V001.MESSAGE, added.kind);
    assertEquals("11111111", added.fromId);
    assertEquals("22222222", added.toId);
    assertEquals("again", added.text);
    assertNotNull(added.id);
    assertNull(added.change);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isMessageToolArmed());
    assertFalse(editing.hasPendingMessage());
  }

  /** The tool for returns draws a return, which starts at a bar. */
  @Test
  void returnKind() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
      + "  activation (eeeeee01) 11111111 from aaaaaaa1 to aaaaaaa1\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa1\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    double barBottom = new RecordingSequenceEditorHost(source).renderer().laidOut(parsed(source))
      .activationAreas.get(1).bar.getMaxY();

    draw(editing, MessageKind_V001.RETURN, new Point2D.Double(240, barBottom - 2), ON_A);
    editing.completeMessage("back");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(MessageKind_V001.RETURN, added.kind);
    assertEquals("22222222", added.fromId);
  }

  /** The tool for asynchronous messages draws an async message. */
  @Test
  void asyncKind() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.ASYNC, ON_A, ON_B);
    editing.completeMessage("notify");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(MessageKind_V001.ASYNC, added.kind);
    assertTrue(editing.source().contains("async ("), editing.source());
  }

  /** The message waits for its text with a place for it, centered between the lifelines. It is not reported yet. */
  @Test
  void pendingMessageWaitsForText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B);

    assertEquals(170, editing.pendingMessageArea().textArea.getCenterX(), 0.001);
    assertEquals(80, editing.pendingMessageArea().textArea.getWidth(), 0.001);
    assertEquals(THREE_LIFELINES, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** An empty text drops the new message again, with the IDs its lifelines got, and the history has no entry. */
  @Test
  void emptyTextDropsMessage() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A at(100)\n  lifeline B at(300)\n}";
    RecordingSequenceEditorHost withoutIds = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, withoutIds);
    draw(editing, MessageKind_V001.MESSAGE, ON_A, new Point2D.Double(300, 5));

    editing.completeMessage("  ");

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, withoutIds.reportedCount());
    assertFalse(editing.canUndo());
    editing.selectAt(ON_A);
    assertNull(editing.selectedLifeline().id);
    draw(editing, MessageKind_V001.MESSAGE, ON_A, new Point2D.Double(300, 5));
    editing.completeMessage("now with text");
    assertEquals(1, parsed(editing.source()).messages().size());
  }

  /** A drag which doesn't end at another lifeline adds nothing: not on empty ground, not on the lifeline it started at. */
  @Test
  void noTargetNoMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_NOTHING);
    assertFalse(editing.hasPendingMessage());

    editing.startDrawing(ON_A, 4);
    editing.dragTo(new Point2D.Double(110, 5));
    editing.endDrag();
    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }

  /** A press on empty ground with the tool armed draws nothing. */
  @Test
  void noStartNoMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.MESSAGE, ON_NOTHING, ON_B);

    assertFalse(editing.hasPendingMessage());
  }

  /** The user can drop the message when asked for its text, and Esc stops a message which is being drawn. */
  @Test
  void cancelledMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B);

    editing.cancelPendingMessage();

    assertFalse(editing.hasPendingMessage());
    assertEquals(THREE_LIFELINES, editing.source());

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(ON_A, 4);
    editing.dragTo(ON_B);

    assertTrue(editing.cancelDrag());
    assertEquals(0, host.reportedCount());
  }

  /** A lifeline which has no ID gets one, because the message refers to its lifelines by ID. */
  @Test
  void lifelinesGetIds() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A at(100)\n  lifeline B at(300)\n}";
    RecordingSequenceEditorHost withoutIds = new RecordingSequenceEditorHost(source);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, withoutIds);

    draw(editing, MessageKind_V001.MESSAGE, ON_A, new Point2D.Double(300, 5));
    editing.completeMessage("hello");

    SequenceDiagramModel_V001 diagram = parsed(editing.source());
    assertNotNull(diagram.lifelines().get(0).id);
    assertNotNull(diagram.lifelines().get(1).id);
    assertEquals(diagram.lifelines().get(0).id, diagram.messages().get(0).fromId);
    assertEquals(diagram.lifelines().get(1).id, diagram.messages().get(0).toId);
  }

  /** While changes are tracked, the message is marked as added by the change set. */
  @Test
  void addedInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B);
    editing.completeMessage("tracked");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(ChangeType_V001.ADDED, added.change.type);
    assertEquals("yellow", added.change.changeSet);
  }

  /** Undo takes the message away, redo brings it back. */
  @Test
  void undoAndRedo() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B);
    editing.completeMessage("again");
    String withMessage = editing.source();

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());

    editing.redo();

    assertEquals(withMessage, editing.source());
  }

  /** A lifeline which a delete has destroyed takes no message, neither at its start nor at its end. */
  @Test
  void noMessageAtDeletedLifeline() throws SequenceDiagramParseException {
    assertNoMessageAtLifelineB("  delete 11111111 -> 22222222\n}");
  }

  /** A lifeline which a destroy has ended takes no message, neither at its start nor at its end. */
  @Test
  void noMessageAtDestroyedLifeline() throws SequenceDiagramParseException {
    assertNoMessageAtLifelineB("  destroy 22222222\n}");
  }

  private static void assertNoMessageAtLifelineB(String ending) throws SequenceDiagramParseException {
    String source = THREE_LIFELINES.substring(0, THREE_LIFELINES.length() - 1) + ending;
    SequenceDiagramEditing endedAtB = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));

    endedAtB.toggleMessageTool(MessageKind_V001.MESSAGE);
    drag(endedAtB, ON_A, ON_B);
    assertFalse(endedAtB.hasPendingMessage());

    drag(endedAtB, ON_B, ON_A);
    assertFalse(endedAtB.hasPendingMessage());
    assertEquals(source, endedAtB.source());
  }

  /** A delete is complete without a text: the empty text keeps it, and the target has ended. */
  @Test
  void deleteWithoutText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.DELETE, ON_A, ON_B);
    editing.completeMessage("");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(MessageKind_V001.DELETE, added.kind);
    assertEquals("22222222", added.toId);
    assertNull(added.text);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isMessageToolArmed());
    assertTrue(parsed(editing.source()).isEnded("22222222"));
  }

  /** A delete may have a text, and while changes are tracked it is marked as added. */
  @Test
  void deleteWithTextInChangeMode() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.DELETE, ON_A, ON_B);
    editing.completeMessage("close");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals("close", added.text);
    assertEquals(ChangeType_V001.ADDED, added.change.type);
  }

  /** The lifeline which a delete has destroyed takes no further delete. */
  @Test
  void noSecondDelete() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    draw(editing, MessageKind_V001.DELETE, ON_A, ON_B);
    editing.completeMessage("");
    String withDelete = editing.source();

    draw(editing, MessageKind_V001.DELETE, ON_A, ON_B);

    assertFalse(editing.hasPendingMessage());
    assertEquals(withDelete, editing.source());
  }

  /** A create is drawn like a message, complete without a text, and moves the head of its lifeline down. */
  @Test
  void createKind() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.CREATE, ON_A, ON_C);
    editing.completeMessage("");

    MessageModel_V001 added = parsed(editing.source()).messages().get(1);
    assertEquals(MessageKind_V001.CREATE, added.kind);
    assertEquals("33333333", added.toId);
    assertNull(added.text);
    assertTrue(editing.source().contains("create ("), editing.source());
    assertEquals(1, host.reportedCount());
  }

  /** A create ends only at a lifeline which no message has touched yet, so the diagram stays valid. */
  @Test
  void createOnlyAtUntouchedLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    draw(editing, MessageKind_V001.CREATE, ON_A, ON_B);

    assertFalse(editing.hasPendingMessage());
    assertEquals(THREE_LIFELINES, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** The tool for a create refuses a lifeline which a delete has destroyed too. */
  @Test
  void createAtEndedLifeline() throws SequenceDiagramParseException {
    String source = THREE_LIFELINES.substring(0, THREE_LIFELINES.length() - 1)
      + "  delete 11111111 -> 22222222\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));

    draw(editing, MessageKind_V001.CREATE, ON_A, ON_B);

    assertFalse(editing.hasPendingMessage());
    assertEquals(source, editing.source());
  }

  /** The head of a constructed lifeline stands lower, at the height of the create arrow, and dragging works there. */
  @Test
  void draggingAConstructedHead() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    draw(editing, MessageKind_V001.CREATE, ON_A, ON_C);
    editing.completeMessage("");

    Rectangle2D.Double headBefore = headOfC(editing);
    assertTrue(headBefore.getY() > 0, "the head of the constructed lifeline stands lower");

    editing.selectAt(new Point2D.Double(headBefore.getCenterX(), headBefore.getY() + 1));
    assertEquals("C", editing.selectedLifeline().name);
    editing.startDrag(new Point2D.Double(headBefore.getCenterX(), headBefore.getY() + 1));
    editing.dragTo(new Point2D.Double(headBefore.getCenterX() + 40, headBefore.getY() + 1));
    editing.endDrag();

    assertEquals(2, host.reportedCount());
    assertEquals(headBefore.getY(), headOfC(editing).getY(), 0.001, "the head keeps its height when moved");
  }

  private Rectangle2D.Double headOfC(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(parsed(editing.source())).lifelineAreas.stream()
      .filter(area -> area.lifeline.name.equals("C")).findFirst().get().head;
  }

  private static void drag(SequenceDiagramEditing editing, Point2D from, Point2D to) {
    editing.startDrawing(from, 4);
    editing.dragTo(to);
    editing.endDrag();
  }

  /** While the tool is armed, the lifeline under the mouse is marked before anything is pressed: a frame around its head
   * and a thicker line, so that the user sees whether the mouse has caught it. Nothing else is marked. */
  @Test
  void hoveredLifelineIsMarked() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);

    assertTrue(editing.hoverAt(ON_B, 4));

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getCenterX(), 0.001);
    assertEquals(SELECTED_LINE_WIDTH, lifelineLineWidth(editing, 1), 0.001);
    assertEquals(STROKE_WIDTH, lifelineLineWidth(editing, 0), 0.001);
    assertFalse(editing.hoverAt(ON_B, 4), "nothing changed, the canvas needn't be drawn again");

    assertTrue(editing.hoverAt(ON_NOTHING, 4));
    assertTrue(editing.selectionMarks().frames.isEmpty());
    assertEquals(STROKE_WIDTH, lifelineLineWidth(editing, 1), 0.001);
  }

  /** Without an armed tool nothing is marked by hovering, and a press which starts a message takes the mark away. */
  @Test
  void hoverMarksOnlyForTheArmedTool() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    assertFalse(editing.hoverAt(ON_B, 4));
    assertTrue(editing.selectionMarks().frames.isEmpty());

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.hoverAt(ON_A, 4);
    editing.startDrawing(ON_A, 4);

    assertTrue(editing.selectionMarks().frames.isEmpty(), "only the lifeline which the message would end at is marked");
    assertEquals(STROKE_WIDTH, lifelineLineWidth(editing, 0), 0.001);
  }

  /** While the message is drawn, the line of the lifeline it would end at is thicker, and the preview line is horizontal
   * at the height of the press, like the message will be. */
  @Test
  void targetLineAndPreviewWhileDrawing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(ON_A, 4);

    editing.dragTo(new Point2D.Double(240, 50));

    assertEquals(SELECTED_LINE_WIDTH, lifelineLineWidth(editing, 1), 0.001);
    assertEquals(STROKE_WIDTH, lifelineLineWidth(editing, 2), 0.001);
    assertEquals(ON_A.getY(), editing.selectionMarks().connectionLine.getY1(), 0.001);
    assertEquals(ON_A.getY(), editing.selectionMarks().connectionLine.getY2(), 0.001);
    assertEquals(240, editing.selectionMarks().connectionLine.getX2(), 0.001);
  }

  /** @return the width of the dashed line of the lifeline with the index, as the canvas draws it now */
  private double lifelineLineWidth(SequenceDiagramEditing editing, int lifelineIndex)
      throws SequenceDiagramParseException {
    double centerX = host.renderer().laidOut(parsed(editing.source())).lifelineAreas.get(lifelineIndex).centerX();
    return editing.scene().elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
      .filter(line -> line.x1 == centerX && line.x2 == centerX && line.dashed).findFirst().orElseThrow().strokeWidth;
  }

  /** Arming the same tool a second time puts it away. */
  @Test
  void toggledTool() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    assertEquals(MessageKind_V001.MESSAGE, editing.armedMessageKind());

    editing.toggleMessageTool(MessageKind_V001.RETURN);
    assertEquals(MessageKind_V001.RETURN, editing.armedMessageKind());

    editing.toggleMessageTool(MessageKind_V001.RETURN);
    assertFalse(editing.isMessageToolArmed());
  }
}

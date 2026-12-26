package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceMessageTextTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private static SequenceDiagramModel_V001 parsed(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private SequenceDiagramEditing editing() throws SequenceDiagramParseException {
    return new SequenceDiagramEditing(THREE_LIFELINES, host);
  }

  /** The place of the text of the only message of the diagram, as the user sees it. */
  private static MessageArea messageArea() throws SequenceDiagramParseException {
    return new SequenceDiagramRenderer(ChangeColors.NONE, "x").laidOut(parsed(THREE_LIFELINES)).messageAreas.get(0);
  }

  private static MessageModel_V001 firstMessage(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return parsed(editing.source()).messages().get(0);
  }

  /** The text of a message and its arrow are where a double click edits the text, other places aren't. */
  @Test
  void editableMessageAt() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    MessageArea area = messageArea();

    assertNotNull(editing.editableMessageAt(new Point2D.Double(area.textArea.getCenterX(), area.textArea.getCenterY()), 4));
    assertNotNull(editing.editableMessageAt(new Point2D.Double(area.fromX + 10, area.arrowY + 3), 4));
    assertNull(editing.editableMessageAt(new Point2D.Double(area.fromX + 10, area.arrowY + 30), 4));
    assertNull(editing.editableMessageAt(new Point2D.Double(900, 400), 4));
  }

  /** A new text is one operation of the history, and the same text is none. */
  @Test
  void changedText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    MessageModel_V001 message = editing.editableMessageAt(centerOf(messageArea()), 4).message;

    editing.setMessageText(message, "go");
    assertEquals(0, host.reportedCount());

    editing.setMessageText(editing.editableMessageAt(centerOf(messageArea()), 4).message, "go on");

    assertEquals("go on", firstMessage(editing).text);
    assertNull(firstMessage(editing).textChange);
    assertEquals(1, host.reportedCount());
  }

  /** The empty text removes the text of the message, which then stays without text. */
  @Test
  void emptyTextRemovesText() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();

    editing.setMessageText(editing.editableMessageAt(centerOf(messageArea()), 4).message, "");

    assertNull(firstMessage(editing).text);
    assertEquals(1, parsed(editing.source()).messages().size());
  }

  /** While changes are tracked, the new text carries the mark with the old text, which keeps the text from before the
   * change set started, and goes away if the text is set back. */
  @Test
  void trackedText() throws SequenceDiagramParseException {
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = editing();
    MessageModel_V001 message = editing.editableMessageAt(centerOf(messageArea()), 4).message;

    editing.setMessageText(message, "go on");
    assertEquals("yellow", firstMessage(editing).textChange.changeSet);
    assertEquals("go", firstMessage(editing).textChange.backup);

    editing.setMessageText(editing.editableMessageAt(centerOf(messageArea(editing)), 4).message, "go on and on");
    assertEquals("go", firstMessage(editing).textChange.backup);

    editing.setMessageText(editing.editableMessageAt(centerOf(messageArea(editing)), 4).message, "go");
    assertNull(firstMessage(editing).textChange);
    assertEquals("go", firstMessage(editing).text);
  }

  /** The text of a message which a change set added has no mark of its own: accepting the message accepts the text. */
  @Test
  void addedMessageHasNoTextMark() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline A (11111111) at(100)\n  lifeline B (22222222)\n"
      + "  message change(added, yellow) 11111111 -> 22222222 \"go\"\n}";
    RecordingSequenceEditorHost tracking = new RecordingSequenceEditorHost(source);
    tracking.trackedChangeSet = "blue";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, tracking);
    MessageArea area = new SequenceDiagramRenderer(ChangeColors.NONE, "x").laidOut(parsed(source)).messageAreas.get(0);

    editing.setMessageText(editing.editableMessageAt(centerOf(area), 4).message, "go on");

    MessageModel_V001 message = parsed(editing.source()).messages().get(0);
    assertEquals("go on", message.text);
    assertNull(message.textChange);
    assertEquals(ChangeType_V001.ADDED, message.change.type);
  }

  /** Undo takes the new text back, redo brings it back. */
  @Test
  void undoAndRedo() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editing();
    editing.setMessageText(editing.editableMessageAt(centerOf(messageArea()), 4).message, "go on");

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());
    assertTrue(editing.canRedo());

    editing.redo();

    assertEquals("go on", firstMessage(editing).text);
    assertFalse(editing.canRedo());
  }

  private static Point2D centerOf(MessageArea area) {
    return new Point2D.Double(area.textArea.getCenterX(), area.textArea.getCenterY());
  }

  /** The place of the text of the first message as the diagram is now. */
  private MessageArea messageArea(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramRenderer(ChangeColors.NONE, "x").laidOut(parsed(editing.source())).messageAreas.get(0);
  }
}

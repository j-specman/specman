package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A new message stands where the mouse was pressed, between the messages above and below that place (rules 1 to 4 of the
 * editor specification and the order of the messages). */
class SequenceMessagePlacementTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n  lifeline D (44444444) at(520)\n";
  private static final String TWO_MESSAGES = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
    + "  message (aaaaaaa2) y=300 33333333 -> 44444444 \"other\"\n}";

  private static final String FLOWING = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
    + "  message (aaaaaaa2) 33333333 -> 44444444 \"other\"\n"
    + "  message (aaaaaaa3) 22222222 -> 33333333 \"third\"\n}";

  /** The least space between an arrow and the text below it: what the text of a message keeps clear of the arrow above. */
  private static final double CLEARANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(TWO_MESSAGES);

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static SequenceDiagramModel_V001 parsed(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static void draw(SequenceDiagramEditing editing, MessageKind_V001 kind, Point2D from, Point2D to) {
    editing.toggleMessageTool(kind);
    editing.startDrawing(from, 4);
    editing.dragTo(to);
    editing.endDrag();
  }

  private static List<String> texts(SequenceDiagramModel_V001 model) {
    return model.messages().stream().map(message -> message.text).toList();
  }

  private static MessageModel_V001 messageWithText(SequenceDiagramModel_V001 model, String text) {
    return model.messages().stream().filter(message -> text.equals(message.text)).findFirst().orElseThrow();
  }

  /** A message drawn between two others is put between them in the source, with the y where the mouse was. */
  @Test
  void messageBetweenTheOthers() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);

    draw(editing, MessageKind_V001.MESSAGE, at(100, 200), at(240, 200));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    assertEquals(List.of("one", "new", "other"), texts(model));
    assertEquals(200, messageWithText(model, "new").y);
    assertEquals(300, messageWithText(model, "other").y);
  }

  /** A message drawn below the last one is the last one. */
  @Test
  void messageBelowTheLast() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);

    draw(editing, MessageKind_V001.MESSAGE, at(100, 330), at(240, 330));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    assertEquals(List.of("one", "other", "new"), texts(model));
    assertEquals(330, messageWithText(model, "new").y);
  }

  /** A message started in the row of the heads is the last one and has no y, as before. */
  @Test
  void messageFromTheHeadIsAppended() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);

    draw(editing, MessageKind_V001.MESSAGE, at(100, 5), at(240, 5));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    assertEquals(List.of("one", "other", "new"), texts(model));
    assertNull(messageWithText(model, "new").y);
  }

  /** What the new row is in the way of is pushed down: a message of one of its lifelines which follows it, while a message
   * of other lifelines stays. */
  @Test
  void followingMessageOfItsLifelinesIsPushed() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);

    draw(editing, MessageKind_V001.MESSAGE, at(240, 290), at(380, 290));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout layout = host.renderer().laidOut(model);
    assertEquals(List.of("one", "new", "other"), texts(model));
    assertTrue(layout.areaOf(messageWithText(model, "other")).arrowY > layout.areaOf(messageWithText(model, "new")).arrowY);
    assertEquals(100, layout.areaOf(messageWithText(model, "one")).arrowY, 1);
  }

  /** If the user doesn't type a text, nothing is left of the message nor of what it pushed. */
  @Test
  void cancelPutsEverythingBack() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);
    String before = editing.source();

    draw(editing, MessageKind_V001.MESSAGE, at(240, 290), at(380, 290));
    editing.cancelPendingMessage();

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
    draw(editing, MessageKind_V001.MESSAGE, at(100, 330), at(240, 330));
    editing.completeMessage("later");
    assertEquals(List.of("one", "other", "later"), texts(parsed(editing.source())));
  }

  /** If there is room between the messages, nothing which follows the new one moves: neither of the old messages
   * changes its place. */
  @Test
  void nothingMovesWhenThereIsRoom() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(TWO_MESSAGES));

    draw(editing, MessageKind_V001.MESSAGE, at(100, 200), at(240, 200));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    assertEquals(before.messageAreas.get(0).arrowY, after.areaOf(messageWithText(model, "one")).arrowY, 0.001);
    assertEquals(before.messageAreas.get(1).arrowY, after.areaOf(messageWithText(model, "other")).arrowY, 0.001);
  }

  /** The room which is made is the room which is needed: the text of the message which follows stands just clear of the
   * arrow of the new one, closer than the messages stand which are not placed by the user. */
  @Test
  void followingMessageIsPushedOnlyUntilItIsClear() throws Exception {
    String flowing = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "  message (aaaaaaa2) 11111111 -> 22222222 \"other\"\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(flowing, new RecordingSequenceEditorHost(flowing));
    double otherBefore = host.renderer().laidOut(parsed(flowing)).messageAreas.get(1).arrowY;

    draw(editing, MessageKind_V001.MESSAGE, at(100, otherBefore - 20), at(240, otherBefore - 20));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    double newArrow = after.areaOf(messageWithText(model, "new")).arrowY;
    assertEquals(newArrow + CLEARANCE, after.areaOf(messageWithText(model, "other")).textArea.y, 1.01);
    assertTrue(after.areaOf(messageWithText(model, "other")).arrowY - otherBefore < 2 * CLEARANCE + 1);
  }

  /** The text of a new message which would touch the arrow above it is moved down: the message stands as high as it can
   * without touching. */
  @Test
  void newMessageKeepsItsTextClearOfTheArrowAbove() throws Exception {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(TWO_MESSAGES, host);

    draw(editing, MessageKind_V001.MESSAGE, at(100, 105), at(240, 105));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    assertEquals(after.areaOf(messageWithText(model, "one")).arrowY + CLEARANCE,
      after.areaOf(messageWithText(model, "new")).textArea.y, 1.01);
  }

  /** New short bars need room on their lifelines: the bar of a message below is pushed away until the bars don't overlap,
   * although no text touches an arrow. */
  @Test
  void newBarPushesTheBarBelowAway() throws Exception {
    String withBars = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa2) y=140 33333333 -> 44444444 \"other\"\n"
      + "  activation (bbbbbbb1) 33333333 from aaaaaaa2 to aaaaaaa2\n"
      + "  activation (bbbbbbb2) 44444444 from aaaaaaa2 to aaaaaaa2\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(withBars, new RecordingSequenceEditorHost(withBars));

    draw(editing, MessageKind_V001.MESSAGE, at(240, 115), at(380, 115));
    editing.completeMessage("new");

    SequenceDiagramLayout after = host.renderer().laidOut(parsed(editing.source()));
    List<ActivationArea> onC = after.activationAreas.stream()
      .filter(area -> area.activation.lifelineId.equals("33333333")).toList();
    assertEquals(2, onC.size());
    assertTrue(onC.stream().allMatch(area -> area.level == 0));
    assertTrue(after.messageAreas.stream().anyMatch(area -> "other".equals(area.message.text) && area.arrowY > 140));
  }

  /** Until the text is entered nothing moves: the drawn message is shown at the place where the mouse was pressed, over what
   * is there, and every other message stays where it was, also those which would flow along with it. */
  @Test
  void nothingMovesBeforeTheTextIsEntered() throws Exception {
    String flowing = FLOWING;
    SequenceDiagramEditing editing = new SequenceDiagramEditing(flowing, new RecordingSequenceEditorHost(flowing));
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(flowing));
    double secondY = before.messageAreas.get(1).arrowY;
    double thirdY = before.messageAreas.get(2).arrowY;

    draw(editing, MessageKind_V001.MESSAGE, at(100, secondY - 10), at(240, secondY - 10));

    assertTrue(editing.hasPendingMessage());
    assertEquals(secondY - 10, editing.pendingMessageArea().arrowY, 1.01);
    assertEquals(secondY, editing.editableMessageAt(at(450, secondY), 2).arrowY, 0.001);
    assertEquals(thirdY, editing.editableMessageAt(at(240, thirdY), 2).arrowY, 0.001);
  }

  /** What follows the new message moves down together: the distances between the messages below it stay as they were. */
  @Test
  void followingMessagesKeepTheirDistances() throws Exception {
    String stacked = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"first\"\n"
      + "  message (aaaaaaa2) 11111111 -> 22222222 \"other\"\n"
      + "  message (aaaaaaa3) 22222222 -> 11111111 \"third\"\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(stacked, new RecordingSequenceEditorHost(stacked));
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(stacked));
    double secondY = before.messageAreas.get(1).arrowY;
    double thirdY = before.messageAreas.get(2).arrowY;

    draw(editing, MessageKind_V001.MESSAGE, at(100, secondY - 10), at(240, secondY - 10));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    double secondShift = after.areaOf(messageWithText(model, "other")).arrowY - secondY;
    double thirdShift = after.areaOf(messageWithText(model, "third")).arrowY - thirdY;
    assertTrue(secondShift > 0);
    assertEquals(secondShift, thirdShift, 0.001);
  }

  /** A bar which reaches over the place of the new message gets longer, because its return moves down with what follows. */
  @Test
  void barOverTheGapGetsLonger() throws Exception {
    String withBar = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
      + "  return (aaaaaaa2) y=200 22222222 -> 11111111\n"
      + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(withBar, new RecordingSequenceEditorHost(withBar));
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(withBar));

    draw(editing, MessageKind_V001.MESSAGE, at(100, 195), at(240, 195));
    editing.completeMessage("new");

    SequenceDiagramLayout after = host.renderer().laidOut(parsed(editing.source()));
    double returnShift = after.messageAreas.stream().filter(area -> area.message.id.equals("aaaaaaa2"))
      .findFirst().orElseThrow().arrowY - before.messageAreas.get(1).arrowY;
    double growth = after.activationAreas.get(0).bar.height - before.activationAreas.get(0).bar.height;
    assertTrue(returnShift > 0);
    assertEquals(returnShift, growth, 1.01);
  }

  /** Messages over another stretch of the diagram are no obstacle: a message from the Employee to the Portal just above
   * "load profile", which stands between the Portal and the Backend, makes no room, and nothing moves. */
  @Test
  void messageOverAnotherStretchMakesNoRoom() throws Exception {
    String login = "sequencediagram {\n"
      + "  actor Employee (11111111) at(100)\n  lifeline Portal (22222222) at(340)\n  lifeline Backend (33333333) at(580)\n"
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"log in\"\n"
      + "  message (aaaaaaa2) 22222222 -> 33333333 \"check\"\n"
      + "  message (aaaaaaa3) 22222222 -> 33333333 \"load profile\"\n"
      + "  return (aaaaaaa4) 33333333 -> 22222222 \"profile\"\n"
      + "  return (aaaaaaa5) 33333333 -> 22222222 \"ok\"\n"
      + "  return (aaaaaaa6) 22222222 -> 11111111 \"welcome\"\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa6\n"
      + "  activation (eeeeee02) 33333333 from aaaaaaa2 to aaaaaaa5\n"
      + "  activation (eeeeee03) 33333333 from aaaaaaa3 to aaaaaaa4\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(login, new RecordingSequenceEditorHost(login));
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(login));
    double loadY = before.messageAreas.get(2).arrowY;

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(at(100, loadY - 8), 4);
    editing.dragTo(at(340, loadY - 8));
    editing.endDrag();
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    for (int i = 0; i < 6; i++) {
      MessageModel_V001 old = before.messageAreas.get(i).message;
      MessageModel_V001 same = model.messages().stream().filter(message -> old.id.equals(message.id)).findFirst().orElseThrow();
      assertEquals(before.messageAreas.get(i).arrowY, after.areaOf(same).arrowY, 0.001, old.text);
    }
  }

  /** A fragment below the new message stays where it is, when nothing touches it: the box doesn't move by a fraction. */
  @Test
  void fragmentBelowStaysWhereItIs() throws Exception {
    String withFragment = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) 11111111 -> 22222222 \"first\"\n"
      + "  message (aaaaaaa2) 33333333 -> 44444444 \"other\"\n"
      + "  fragment (fffffff1) alt covers 33333333 44444444 {\n"
      + "    operand \"x\" {\n      message (aaaaaaa3) 33333333 -> 44444444 \"inside\"\n    }\n  }\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(withFragment, new RecordingSequenceEditorHost(withFragment));
    SequenceDiagramLayout before = host.renderer().laidOut(parsed(withFragment));
    double otherY = before.messageAreas.get(1).arrowY;

    draw(editing, MessageKind_V001.MESSAGE, at(100, otherY - 8), at(240, otherY - 8));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    assertEquals(before.fragmentAreas.get(0).box.y, after.fragmentAreas.get(0).box.y, 0.001);
    assertEquals(before.fragmentAreas.get(0).box.height, after.fragmentAreas.get(0).box.height, 0.001);
    assertEquals(otherY, after.areaOf(messageWithText(model, "other")).arrowY, 0.001);
  }

  /** In the rows of a fragment no message is drawn yet. */
  @Test
  void noMessageInsideOfFragment() throws Exception {
    String withFragment = "sequencediagram {\n" + LIFELINES
      + "  fragment (fffffff1) alt covers 11111111 22222222 {\n"
      + "    operand \"x\" {\n      message (aaaaaaa1) y=200 11111111 -> 22222222 \"one\"\n    }\n  }\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(withFragment, new RecordingSequenceEditorHost(withFragment));

    draw(editing, MessageKind_V001.MESSAGE, at(100, 200), at(240, 200));

    assertFalse(editing.hasPendingMessage());
  }

  /** A synchronous call into the activation which is running at its target starts a nested one (rule 4); an asynchronous
   * message doesn't. */
  @Test
  void callIntoRunningActivationNests() throws Exception {
    String running = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "  return (aaaaaaa2) y=400 22222222 -> 11111111\n"
      + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
    SequenceDiagramEditing sync = new SequenceDiagramEditing(running, new RecordingSequenceEditorHost(running));
    SequenceDiagramEditing async = new SequenceDiagramEditing(running, new RecordingSequenceEditorHost(running));

    draw(sync, MessageKind_V001.MESSAGE, at(380, 250), at(240, 250));
    sync.completeMessage("nested");
    draw(async, MessageKind_V001.ASYNC, at(380, 250), at(240, 250));
    async.completeMessage("quiet");

    SequenceDiagramModel_V001 nested = parsed(sync.source());
    MessageModel_V001 call = messageWithText(nested, "nested");
    ActivationModel_V001 nestedBar = nested.activations().stream()
      .filter(activation -> activation.lifelineId.equals("22222222") && call.id.equals(activation.fromId))
      .findFirst().orElseThrow();
    assertEquals(nestedBar.id, call.toActivationId);
    SequenceDiagramModel_V001 quiet = parsed(async.source());
    assertFalse(quiet.activations().stream().anyMatch(activation -> activation.lifelineId.equals("22222222")
      && messageWithText(quiet, "quiet").id.equals(activation.fromId)));
  }

  /** A destroy below the new message moves with the gap, if it has to, and the lifeline still ends below the new message. */
  @Test
  void destroyBelowStaysBelowTheNewMessage() throws Exception {
    String withDestroy = "sequencediagram {\n" + LIFELINES
      + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"one\"\n"
      + "  destroy (ddddddd1) y=140 33333333\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(withDestroy, new RecordingSequenceEditorHost(withDestroy));

    draw(editing, MessageKind_V001.MESSAGE, at(100, 135), at(240, 135));
    editing.completeMessage("new");

    SequenceDiagramModel_V001 model = parsed(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    assertEquals(List.of("one", "new"), texts(model));
    assertTrue(after.destroyAreas.get(0).y > after.areaOf(messageWithText(model, "new")).arrowY);
  }
}

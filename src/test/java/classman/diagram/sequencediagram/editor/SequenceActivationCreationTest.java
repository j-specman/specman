package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SequenceActivationCreationTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  lifeline C (33333333)\n";
  private static final String EMPTY = LIFELINES + "}";
  private static final String BAR_ON_B = LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"go\"\n  activation (eeeeee01) 22222222 from aaaaaaa1\n}";
  private static final Point2D ON_A = new Point2D.Double(100, 5);
  private static final Point2D ON_B = new Point2D.Double(240, 5);
  private static final Point2D ON_C = new Point2D.Double(380, 5);

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static List<String> lifelinesOfNew(SequenceDiagramEditing editing, int knownActivations)
      throws SequenceDiagramParseException {
    List<ActivationModel_V001> all = parse(editing.source()).activations();
    return all.subList(knownActivations, all.size()).stream().map(activation -> activation.lifelineId).toList();
  }

  private static void draw(SequenceDiagramEditing editing, MessageKind_V001 kind, Point2D from, Point2D to,
                           String text) {
    editing.toggleMessageTool(kind);
    editing.startDrawing(from, 4);
    editing.dragTo(to);
    editing.endDrag();
    editing.completeMessage(text);
  }

  /** A new message gets a short bar at each of its two lifelines, which starts and ends at it, as part of the one
   * operation which adds the message. */
  @Test
  void barsAtBothEnds() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(EMPTY, host);

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B, "call");

    SequenceDiagramModel_V001 model = parse(editing.source());
    String messageId = model.messages().get(0).id;
    assertEquals(List.of("11111111", "22222222"), lifelinesOfNew(editing, 0));
    for (ActivationModel_V001 activation : model.activations()) {
      assertNotNull(activation.id);
      assertEquals(messageId, activation.fromId);
      assertEquals(messageId, activation.toId);
    }
    assertEquals(2, host.renderer().laidOut(model).activationAreas.size());
    assertEquals(1, host.reportedCount());
  }

  /** Where a bar is at the row of the message already, no new one is made, which includes a bar which runs on to the end
   * of its lifeline. */
  @Test
  void noBarWhereOneIsAlready() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(BAR_ON_B);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(BAR_ON_B, host);

    draw(editing, MessageKind_V001.MESSAGE, ON_B, ON_C, "call on");

    assertEquals(List.of("33333333"), lifelinesOfNew(editing, 1));
  }

  /** The head of a constructed lifeline and the X of a deleted one get no bar. */
  @Test
  void noBarAtCreateAndDeleteTarget() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    SequenceDiagramEditing creating = new SequenceDiagramEditing(EMPTY, host);
    SequenceDiagramEditing deleting = new SequenceDiagramEditing(EMPTY, host);

    draw(creating, MessageKind_V001.CREATE, ON_A, ON_C, "new");
    draw(deleting, MessageKind_V001.DELETE, ON_A, ON_C, "kill");

    assertEquals(List.of("11111111"), lifelinesOfNew(creating, 0));
    assertEquals(List.of("11111111"), lifelinesOfNew(deleting, 0));
  }

  /** While changes are tracked, the bars are added like the message. */
  @Test
  void trackedBarsAreMarkedAdded() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(EMPTY, host);

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B, "call");

    for (ActivationModel_V001 activation : parse(editing.source()).activations()) {
      assertEquals(ChangeType_V001.ADDED, activation.change.type);
      assertEquals("yellow", activation.change.changeSet);
    }
  }

  private static final String CALL_WITH_BARS = LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
    + "  activation (eeeeee01) 11111111 from aaaaaaa1 to aaaaaaa1\n"
    + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa1\n}";

  private static ActivationModel_V001 activationOf(SequenceDiagramModel_V001 model, String lifelineId, String fromId) {
    return model.activations().stream()
      .filter(activation -> activation.lifelineId.equals(lifelineId) && activation.fromId.equals(fromId))
      .findFirst().orElseThrow();
  }

  /** The point on the bar of the lifeline which the message started, a little above its bottom: where a click starts a
   * return, which has to start at a bar. */
  private static Point2D onBar(SequenceDiagramEditing editing, RecordingSequenceEditorHost host, String lifelineId,
                               String fromId, double x) throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 model = parse(editing.source());
    ActivationArea area = host.renderer().laidOut(model).areaOf(activationOf(model, lifelineId, fromId));
    return new Point2D.Double(x, area.bar.getMaxY() - 2);
  }

  /** A return ends at the bar which its call left, and adds no bar of its own. */
  @Test
  void returnEndsAtTheBarOfItsCall() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(EMPTY, host);

    draw(editing, MessageKind_V001.MESSAGE, ON_A, ON_B, "call");
    String call = parse(editing.source()).messages().get(0).id;
    draw(editing, MessageKind_V001.RETURN, onBar(editing, host, "22222222", call, 240), ON_A, "ok");

    SequenceDiagramModel_V001 model = parse(editing.source());
    assertEquals(2, model.activations().size());
    assertEquals(activationOf(model, "11111111", call).id, model.messages().get(1).toActivationId);
  }

  /** The bar of the lifeline which sent an asynchronous message is the one a return goes back to as well: the rule is about
   * bars, not about which calls are answered. */
  @Test
  void returnAfterAsyncMessageGoesBackToo() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(EMPTY, host);

    draw(editing, MessageKind_V001.ASYNC, ON_A, ON_B, "tell");
    String tell = parse(editing.source()).messages().get(0).id;
    draw(editing, MessageKind_V001.RETURN, onBar(editing, host, "22222222", tell, 240), ON_A, "ok");

    SequenceDiagramModel_V001 model = parse(editing.source());
    assertEquals(2, model.activations().size());
    assertEquals(activationOf(model, "11111111", tell).id, model.messages().get(1).toActivationId);
  }

  private static final String CALL_WITH_LONG_BAR = LIFELINES
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\"\n"
    + "  activation (eeeeee01) 11111111 from aaaaaaa1 to aaaaaaa1\n"
    + "  activation (eeeeee02) 22222222 from aaaaaaa1 to aaaaaaa1 extend=60\n}";

  /** While changes are tracked, the bar of an older call stays as it is, as rejecting the return would delete it with it.
   * The return gets a short bar instead. */
  @Test
  void trackedReturnLeavesTheBarOfAnOlderCall() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(CALL_WITH_LONG_BAR);
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(CALL_WITH_LONG_BAR, host);

    draw(editing, MessageKind_V001.RETURN, onBar(editing, host, "22222222", "aaaaaaa1", 240), ON_A, "ok");

    SequenceDiagramModel_V001 model = parse(editing.source());
    assertEquals("aaaaaaa1", activationOf(model, "11111111", "aaaaaaa1").toId);
    assertEquals(3, model.activations().size());
  }

  /** While changes are tracked, the bar which the same change set has added with the call does reach down to the return. */
  @Test
  void trackedReturnExtendsTheBarOfANewCall() throws SequenceDiagramParseException {
    String addedBar = CALL_WITH_LONG_BAR.replace("activation (eeeeee01)", "activation (eeeeee01) change(added, yellow)");
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(addedBar);
    host.trackedChangeSet = "yellow";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(addedBar, host);

    draw(editing, MessageKind_V001.RETURN, onBar(editing, host, "22222222", "aaaaaaa1", 240), ON_A, "ok");

    SequenceDiagramModel_V001 model = parse(editing.source());
    assertEquals(model.messages().get(1).id, activationOf(model, "11111111", "aaaaaaa1").toId);
    assertEquals(2, model.activations().size());
  }

  /** A message which is cancelled leaves no bars behind. */
  @Test
  void cancelledMessageAddsNothing() throws SequenceDiagramParseException {
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(EMPTY);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(EMPTY, host);

    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(ON_A, 4);
    editing.dragTo(ON_B);
    editing.endDrag();
    editing.cancelPendingMessage();

    assertEquals(0, parse(editing.source()).activations().size());
    assertEquals(0, host.reportedCount());
  }
}

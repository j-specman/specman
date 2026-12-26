package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hanging the end of a message onto another lifeline by dropping its handle (rule 12 of the editor PDF). */
class SequenceMessageRehangingTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  lifeline C (33333333) at(700)\n  lifeline D (44444444) at(1000)\n";
  private static final String RUNNING_D = "  message (aaaaaaa0) 11111111 -> 44444444 \"first\" arrives(bbbbbbb0)\n";
  private static final String BAR_D = "  activation (bbbbbbb0) 44444444 from aaaaaaa0 to aaaaaaa0 extend=300\n";
  private static final String WORK = "sequencediagram {\n" + LIFELINES + RUNNING_D
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  async (aaaaaaa2) 22222222 -> 33333333 \"work\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  return (aaaaaaa3) 22222222 -> 11111111 leaves(bbbbbbb1)\n" + BAR_D
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa3\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa2\n}";
  private static final String LAST_AT_BAR = "sequencediagram {\n" + LIFELINES + RUNNING_D
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  async (aaaaaaa2) 22222222 -> 33333333 \"work\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n" + BAR_D
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa2 to aaaaaaa2\n}";
  private static final String CALL = "sequencediagram {\n" + LIFELINES + RUNNING_D
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n" + BAR_D
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa1\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramModel_V001 modelOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(modelOf(editing));
  }

  private MessageArea messageArea(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    return layoutOf(editing).messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  private MessageModel_V001 message(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    return modelOf(editing).messages().stream().filter(candidate -> id.equals(candidate.id)).findFirst().orElseThrow();
  }

  private List<ActivationModel_V001> barsOf(SequenceDiagramEditing editing, String lifelineId)
      throws SequenceDiagramParseException {
    return modelOf(editing).activations().stream().filter(bar -> lifelineId.equals(bar.lifelineId)).toList();
  }

  private ActivationArea hangingBar(SequenceDiagramEditing editing, String messageId, boolean atStart)
      throws SequenceDiagramParseException {
    SequenceDiagramLayout layout = layoutOf(editing);
    MessageArea area = layout.messageAreas.stream().filter(candidate -> messageId.equals(candidate.message.id))
      .findFirst().orElseThrow();
    return layout.activationOf(area.message, atStart);
  }

  /** Selects the message, presses the handle at the end (false: start) and drops it at the x, at the y of the arrow. */
  private void hang(SequenceDiagramEditing editing, String id, boolean atStart, double x)
      throws SequenceDiagramParseException {
    MessageArea area = messageArea(editing, id);
    editing.selectAt(new Point2D.Double((area.fromX + area.toX) / 2, area.arrowY), TOLERANCE);
    Point2D handle = new Point2D.Double(atStart ? area.fromX : area.toX, area.arrowY);
    editing.selectAt(handle, TOLERANCE);
    editing.startDrag(handle, TOLERANCE);
    editing.dragTo(new Point2D.Double(x, area.arrowY));
    editing.endDrag();
  }

  /** The end which started a short bar, dropped on a running bar: the end hangs at that bar, the short bar is gone, the
   * message stays where it was. One operation. */
  @Test
  void endHangsAtRunningBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WORK);
    double before = messageArea(editing, "aaaaaaa2").arrowY;

    hang(editing, "aaaaaaa2", false, 1000);

    assertEquals(1, host.reportedCount());
    assertEquals("44444444", message(editing, "aaaaaaa2").toId);
    assertTrue(barsOf(editing, "33333333").isEmpty());
    MessageArea after = messageArea(editing, "aaaaaaa2");
    assertEquals(before, after.arrowY, 1);
    ActivationArea hanging = hangingBar(editing, "aaaaaaa2", false);
    assertEquals("bbbbbbb0", hanging.activation.id);
    assertEquals("bbbbbbb0", message(editing, "aaaaaaa2").toActivationId);
  }

  /** Dropped on a lifeline without a bar: the end gets a short bar of its own there, which it starts. */
  @Test
  void endGetsShortBarOnBareLifeline() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WORK);

    hang(editing, "aaaaaaa2", false, 100);

    assertEquals("11111111", message(editing, "aaaaaaa2").toId);
    List<ActivationModel_V001> bars = barsOf(editing, "11111111");
    assertEquals(1, bars.size());
    assertEquals("aaaaaaa2", bars.get(0).fromId);
    assertTrue(barsOf(editing, "33333333").isEmpty());
  }

  /** A bar which the message ended ends at the last message which stays at it, without an extension, when the message
   * leaves it at its start. */
  @Test
  void oldBarEndsAtItsLastMessage() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LAST_AT_BAR);

    hang(editing, "aaaaaaa2", true, 1000);

    assertEquals("44444444", message(editing, "aaaaaaa2").fromId);
    ActivationModel_V001 old = barsOf(editing, "22222222").get(0);
    assertEquals("aaaaaaa1", old.toId);
    assertEquals(0, old.extension);
  }

  /** The target of a call dropped on a running bar starts a nested bar there (rule 4). */
  @Test
  void callOverRunningBarStartsNestedBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(CALL);

    hang(editing, "aaaaaaa1", false, 1000);

    assertEquals("44444444", message(editing, "aaaaaaa1").toId);
    assertTrue(barsOf(editing, "22222222").isEmpty());
    List<ActivationModel_V001> bars = barsOf(editing, "44444444");
    assertEquals(2, bars.size());
    assertTrue(bars.stream().anyMatch(bar -> "aaaaaaa1".equals(bar.fromId)));
    ActivationArea nested = hangingBar(editing, "aaaaaaa1", false);
    assertTrue(nested.level > 0);
  }

  /** The end of a message whose bar has other messages stays: no handle, so the press is a drag of the arrow which
   * doesn't move. */
  @Test
  void endAtBarWithOtherMessagesCannotLeave() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WORK);
    String before = editing.source();

    hang(editing, "aaaaaaa1", false, 1000);

    assertEquals(before, editing.source());
  }

  /** Dropped on the own lifeline or on none, nothing changes. */
  @Test
  void dropOnOwnLifelineChangesNothing() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WORK);
    String before = editing.source();

    hang(editing, "aaaaaaa2", false, 700);
    hang(editing, "aaaaaaa2", false, 550);

    assertEquals(before, editing.source());
    assertEquals(0, host.reportedCount());
  }

  /** While changes are tracked a bar which the change set didn't add can't go, so its message has no handle there. */
  @Test
  void trackedChangesKeepOldBars() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(WORK);
    host.trackedChangeSet = "yellow";

    hang(editing, "aaaaaaa2", false, 1000);

    assertEquals("33333333", message(editing, "aaaaaaa2").toId);
  }

  /** A bar which a change set has removed can't go either: it has a change mark, but not the one of an added bar. */
  @Test
  void trackedRemovedBarStays() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(
      WORK.replace("activation (bbbbbbb2)", "activation (bbbbbbb2) change(removed, yellow)"));
    host.trackedChangeSet = "yellow";

    hang(editing, "aaaaaaa2", false, 1000);

    assertEquals("33333333", message(editing, "aaaaaaa2").toId);
  }

  /** A new bar made by a hanging is marked as added while changes are tracked; the message itself is not marked. */
  @Test
  void newBarIsMarkedAsAdded() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(LAST_AT_BAR);
    host.trackedChangeSet = "yellow";

    hang(editing, "aaaaaaa2", true, 100);

    assertEquals("11111111", message(editing, "aaaaaaa2").fromId);
    List<ActivationModel_V001> added = barsOf(editing, "11111111");
    assertEquals(1, added.size());
    assertNotNull(added.get(0).change);
    assertNull(message(editing, "aaaaaaa2").change);
  }
}

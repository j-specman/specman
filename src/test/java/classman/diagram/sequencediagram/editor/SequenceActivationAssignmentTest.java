package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The editor writes which bar each end of each message hangs at into the file, see {@link ActivationAssignments}. */
class SequenceActivationAssignmentTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String LIFELINES = "sequencediagram {\n  lifeline A (11111111) at(100)\n"
    + "  lifeline B (22222222)\n  lifeline C (33333333)\n";
  private static final Point2D ON_A = new Point2D.Double(100, 5);
  private static final Point2D ON_C = new Point2D.Double(380, 5);

  private static SequenceDiagramModel_V001 parse(String source) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(source);
  }

  private static void drawFromAToC(SequenceDiagramEditing editing) {
    editing.toggleMessageTool(MessageKind_V001.MESSAGE);
    editing.startDrawing(ON_A, 4);
    editing.dragTo(ON_C);
    editing.endDrag();
    editing.completeMessage("x");
  }

  private static String barIdOn(SequenceDiagramModel_V001 model, String lifelineId) {
    return model.activations().stream().filter(activation -> activation.lifelineId.equals(lifelineId))
      .map(activation -> activation.id).findFirst().orElseThrow();
  }

  /** A message which the user draws names the bars which the editor makes for it at both ends. */
  @Test
  void drawnMessageNamesItsActivations() throws SequenceDiagramParseException {
    String empty = LIFELINES + "}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(empty, new RecordingSequenceEditorHost(empty));

    drawFromAToC(editing);

    SequenceDiagramModel_V001 model = parse(editing.source());
    MessageModel_V001 message = model.messages().get(0);
    assertNotNull(message.fromActivationId);
    assertEquals(barIdOn(model, "11111111"), message.fromActivationId);
    assertEquals(barIdOn(model, "33333333"), message.toActivationId);
  }

  /** The first edit names the bars of the messages which a file doesn't name yet, as the layout derived them, and the
   * arrows stay where they were: a message inside a nested pair hangs at the inner bar, a call and a return at the bars
   * which they start and end. */
  @Test
  void firstEditNamesTheDerivedActivations() throws SequenceDiagramParseException {
    String nested = LIFELINES
      + "  message (aaaaaaa1) 11111111 -> 22222222\n  message (aaaaaaa2) 11111111 -> 22222222\n"
      + "  message (aaaaaaa5) 11111111 -> 22222222\n"
      + "  return (aaaaaaa3) 22222222 -> 11111111\n  return (aaaaaaa4) 22222222 -> 11111111\n"
      + "  activation (eeeeee01) 22222222 from aaaaaaa1 to aaaaaaa4\n"
      + "  activation (eeeeee02) 22222222 from aaaaaaa2 to aaaaaaa3\n}";
    RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(nested);
    SequenceDiagramEditing editing = new SequenceDiagramEditing(nested, host);
    SequenceDiagramLayout before = host.renderer().laidOut(parse(nested));

    drawFromAToC(editing);

    SequenceDiagramModel_V001 model = parse(editing.source());
    SequenceDiagramLayout after = host.renderer().laidOut(model);
    List<MessageModel_V001> messages = model.messages();
    assertEquals("eeeeee01", messages.get(0).toActivationId);
    assertEquals("eeeeee02", messages.get(1).toActivationId);
    assertEquals("eeeeee02", messages.get(2).toActivationId);
    assertEquals("eeeeee02", messages.get(3).fromActivationId);
    assertEquals("eeeeee01", messages.get(4).fromActivationId);
    for (int i = 0; i < 5; i++) {
      assertEquals(before.messageAreas.get(i).fromX, after.messageAreas.get(i).fromX, 0.001);
      assertEquals(before.messageAreas.get(i).toX, after.messageAreas.get(i).toX, 0.001);
    }
  }

  /** A bar which gets named gets an ID if the file gave it none. */
  @Test
  void activationWithoutIdGetsOne() throws SequenceDiagramParseException {
    String source = LIFELINES + "  message (aaaaaaa1) 11111111 -> 22222222\n  activation 22222222 from aaaaaaa1\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));

    drawFromAToC(editing);

    SequenceDiagramModel_V001 model = parse(editing.source());
    ActivationModel_V001 bar = model.activations().get(0);
    assertNotNull(bar.id);
    assertEquals(bar.id, model.messages().get(0).toActivationId);
  }

  /** The dot of a lost message has no bar and stays unnamed, the other end is named. */
  @Test
  void lostEndStaysUnnamed() throws SequenceDiagramParseException {
    String source = LIFELINES + "  message (aaaaaaa1) 11111111 -> lost \"x\"\n"
      + "  activation (eeeeee01) 11111111 from aaaaaaa1\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));

    drawFromAToC(editing);

    MessageModel_V001 lost = parse(editing.source()).messages().get(0);
    assertEquals("eeeeee01", lost.fromActivationId);
    assertNull(lost.toActivationId);
  }
}

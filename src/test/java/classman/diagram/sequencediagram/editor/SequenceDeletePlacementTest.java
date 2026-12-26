package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deleting changes the picture as little as possible: what is left stays where it was, only bars get shorter. */
class SequenceDeletePlacementTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n  lifeline C (33333333) at(700)\n"
    + "  lifeline D (44444444) at(1000)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"place order\" arrives(bbbbbbb1)\n"
    + "  message (aaaaaaa2) 22222222 -> 44444444 \"open audit trail\" leaves(bbbbbbb1) arrives(bbbbbbb4)\n"
    + "  message (aaaaaaa3) 22222222 -> 33333333 \"check stock\" leaves(bbbbbbb1) arrives(bbbbbbb2)\n"
    + "  return (aaaaaaa4) 33333333 -> 22222222 leaves(bbbbbbb2) arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa5) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa5\n"
    + "  activation (bbbbbbb2) 33333333 from aaaaaaa3 to aaaaaaa4\n"
    + "  activation (bbbbbbb4) 44444444 from aaaaaaa2 to aaaaaaa2\n}";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  private static MessageArea message(SequenceDiagramLayout layout, String id) {
    return layout.messageAreas.stream().filter(area -> id.equals(area.message.id)).findFirst().orElseThrow();
  }

  private static ActivationArea bar(SequenceDiagramLayout layout, String id) {
    return layout.activationAreas.stream().filter(area -> id.equals(area.activation.id)).findFirst().orElseThrow();
  }

  private void delete(SequenceDiagramEditing editing, String id) throws SequenceDiagramParseException {
    MessageArea area = message(layoutOf(editing), id);
    editing.selectAt(new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY), TOLERANCE);
    editing.deleteSelected();
  }

  /** The message which started the bar goes: the next message starts it now, and the bar gets shorter at its top. The
   * messages below don't move. */
  @Test
  void messagesStayWhenFirstOneGoes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    delete(editing, "aaaaaaa1");

    SequenceDiagramLayout after = layoutOf(editing);
    for (String id : new String[] {"aaaaaaa2", "aaaaaaa3", "aaaaaaa4", "aaaaaaa5"}) {
      assertEquals(message(before, id).arrowY, message(after, id).arrowY, 0.01, id);
    }
    assertTrue(bar(after, "bbbbbbb1").bar.y > bar(before, "bbbbbbb1").bar.y);
    assertEquals(bar(before, "bbbbbbb1").bar.getMaxY(), bar(after, "bbbbbbb1").bar.getMaxY(), 0.01);
  }

  /** Only the first message which would move gets a y: the ones below follow it as before. */
  @Test
  void onlyTheFirstFollowerGetsAY() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);

    delete(editing, "aaaaaaa1");

    long withY = new SequenceDiagramParser_V001().parse(editing.source()).messages().stream()
      .filter(message -> message.y != null).count();
    assertEquals(1, withY);
  }

  /** A deletion in the middle leaves the gap, the messages after it keep their places. */
  @Test
  void gapStaysWhenMiddleMessageGoes() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = editingOf(SOURCE);
    SequenceDiagramLayout before = layoutOf(editing);

    delete(editing, "aaaaaaa2");

    SequenceDiagramLayout after = layoutOf(editing);
    assertEquals(message(before, "aaaaaaa3").arrowY, message(after, "aaaaaaa3").arrowY, 0.01);
    assertEquals(message(before, "aaaaaaa5").arrowY, message(after, "aaaaaaa5").arrowY, 0.01);
  }
}

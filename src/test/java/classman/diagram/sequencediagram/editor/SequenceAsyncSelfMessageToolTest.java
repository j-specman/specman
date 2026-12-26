package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool for an asynchronous message from a bar to itself: it starts no nested bar and comes back to the bar it left. */
class SequenceAsyncSelfMessageToolTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) 11111111 -> 22222222 \"call\" arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa2) 22222222 -> 11111111 leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa2\n}";
  private static final double TOLERANCE = 4;

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(SOURCE);
  private final SequenceDiagramEditing editing = newEditing();

  private SequenceDiagramEditing newEditing() {
    try {
      return new SequenceDiagramEditing(SOURCE, host);
    }
    catch (SequenceDiagramParseException cannotHappen) {
      throw new IllegalStateException(cannotHappen);
    }
  }

  private SequenceDiagramModel_V001 parsed() throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(editing.source());
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramModel_V001 model) {
    return host.renderer().laidOut(model);
  }

  private void click(Point2D at) {
    editing.toggleSpecialTool(SpecialMessageTool.SELF_ASYNC);
    editing.startDrawing(at, TOLERANCE);
    editing.endDrag();
  }

  private ActivationArea barB() throws SequenceDiagramParseException {
    return layoutOf(parsed()).activationAreas.get(0);
  }

  /** The message is an async self message, and the bar it leaves is the only bar: both ends hang at it. */
  @Test
  void clickMakesAsyncSelfMessageWithoutNestedBar() throws SequenceDiagramParseException {
    ActivationArea bar = barB();

    click(new Point2D.Double(bar.bar.getCenterX(), bar.bar.getCenterY()));
    editing.completeMessage("audit");

    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 audit = model.messages().get(1);
    assertEquals(MessageKind_V001.ASYNC, audit.kind);
    assertTrue(audit.isSelf());
    assertEquals("audit", audit.text);
    assertEquals(1, model.activations().size());
    assertEquals("bbbbbbb1", audit.fromActivationId);
    assertEquals("bbbbbbb1", audit.toActivationId);
    assertEquals(1, host.reportedCount());
  }

  /** Near the end of the bar the loop would come back below it: the bar gets longer, the arrowhead is never in the air. */
  @Test
  void arrowheadStaysOnTheBarNearItsEnd() throws SequenceDiagramParseException {
    ActivationArea bar = barB();

    click(new Point2D.Double(bar.bar.getCenterX(), bar.bar.getMaxY() - 1));
    editing.completeMessage("audit");

    assertEquals(List.of(), HangingEnds.of(layoutOf(parsed())), editing.source());
  }

  /** While the mouse is down, only the bar is framed: an async message has no nested bar to show. */
  @Test
  void noGhostBarIsShown() throws SequenceDiagramParseException {
    ActivationArea bar = barB();
    editing.toggleSpecialTool(SpecialMessageTool.SELF_ASYNC);

    editing.startDrawing(new Point2D.Double(bar.bar.getCenterX(), bar.bar.getCenterY()), TOLERANCE);

    assertTrue(editing.selectionMarks().placeholders.isEmpty());
    assertEquals(1, editing.selectionMarks().frames.size());
  }
}

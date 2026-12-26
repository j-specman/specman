package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool for a message from a bar to itself: a click on a bar makes a synchronous message which starts a nested bar
 * (rule 9 of the editor PDF), and what lies below moves down together. */
class SequenceSelfMessageToolTest {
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

  /** @return the middle of the bar of B, which is where a click makes the message */
  private Point2D middleOfBarB() throws SequenceDiagramParseException {
    ActivationArea bar = layoutOf(parsed()).activationAreas.get(0);
    return new Point2D.Double(bar.bar.getCenterX(), bar.bar.getCenterY());
  }

  private void click(Point2D at) {
    editing.toggleSpecialTool(SpecialMessageTool.SELF);
    editing.startDrawing(at, TOLERANCE);
    editing.endDrag();
  }

  /** The click makes the message at once, as a pending message which gets its text next, like any new message. */
  @Test
  void clickOnBarMakesPendingMessage() throws SequenceDiagramParseException {
    click(middleOfBarB());

    assertTrue(editing.hasPendingMessage());
    editing.completeMessage("check");
    List<MessageModel_V001> messages = parsed().messages();
    assertEquals(3, messages.size());
    MessageModel_V001 self = messages.get(1);
    assertEquals("check", self.text);
    assertTrue(self.isSelf());
    assertEquals("22222222", self.fromId);
    assertEquals(1, host.reportedCount());
    assertFalse(editing.isToolArmed());
  }

  /** The nested bar belongs to the message: it starts and ends there, and the arrow leaves the old bar and arrives at the
   * new one, as the file says it for every end. */
  @Test
  void messageStartsNestedBar() throws SequenceDiagramParseException {
    click(middleOfBarB());
    editing.completeMessage("check");

    SequenceDiagramModel_V001 model = parsed();
    MessageModel_V001 self = model.messages().get(1);
    ActivationModel_V001 nested = model.activations().stream().filter(bar -> !"bbbbbbb1".equals(bar.id)).findFirst()
      .orElseThrow();
    assertEquals(self.id, nested.fromId);
    assertEquals(self.id, nested.toId);
    assertEquals("bbbbbbb1", self.fromActivationId);
    assertEquals(nested.id, self.toActivationId);
  }

  /** The return below moves down so that the old bar, which ends at it, holds the nested bar with a gap below it. */
  @Test
  void returnMovesDownBelowNestedBar() throws SequenceDiagramParseException {
    double returnYBefore = layoutOf(parsed()).messageAreas.get(1).arrowY;

    click(middleOfBarB());
    editing.completeMessage("check");

    SequenceDiagramLayout layout = layoutOf(parsed());
    assertTrue(layout.messageAreas.get(2).arrowY > returnYBefore);
    ActivationArea outer = barOf(layout, "bbbbbbb1");
    ActivationArea nested = layout.activationAreas.stream().filter(area -> area != outer).findFirst().orElseThrow();
    assertTrue(outer.bar.getMaxY() >= nested.bar.getMaxY() + ActivationArea.NESTING_GAP);
  }

  /** A click at the very bottom of a bar, below its last message, makes the bar longer by an extension, because no
   * message which moves down ends it, and the return stays where it was. */
  @Test
  void barBelowLastMessageGetsExtension() throws SequenceDiagramParseException {
    SequenceDiagramLayout before = layoutOf(parsed());
    double returnYBefore = before.messageAreas.get(1).arrowY;
    ActivationArea bar = barOf(before, "bbbbbbb1");

    click(new Point2D.Double(bar.bar.getCenterX(), bar.bar.getMaxY() - 1));
    editing.completeMessage("check");

    SequenceDiagramModel_V001 model = parsed();
    SequenceDiagramLayout layout = layoutOf(model);
    assertEquals(returnYBefore, layout.messageAreas.get(1).arrowY);
    ActivationArea outer = barOf(layout, "bbbbbbb1");
    ActivationArea nested = layout.activationAreas.stream().filter(area -> area != outer).findFirst().orElseThrow();
    assertTrue(outer.activation.extension > 0);
    assertTrue(outer.bar.getMaxY() >= nested.bar.getMaxY() + ActivationArea.NESTING_GAP);
  }

  private static ActivationArea barOf(SequenceDiagramLayout layout, String id) {
    return layout.activationAreas.stream().filter(area -> id.equals(area.activation.id)).findFirst().orElseThrow();
  }

  /** While the mouse is held the bar is framed and the nested bar is shown as a ghost. */
  @Test
  void pressShowsBarAndGhost() throws SequenceDiagramParseException {
    editing.toggleSpecialTool(SpecialMessageTool.SELF);
    editing.startDrawing(middleOfBarB(), TOLERANCE);

    SelectionMarks marks = editing.selectionMarks();

    assertEquals(1, marks.frames.size());
    assertEquals(1, marks.placeholders.size());
  }

  /** A click on a lifeline without a bar makes nothing. */
  @Test
  void bareLifelineGetsNothing() throws SequenceDiagramParseException {
    click(new Point2D.Double(100, layoutOf(parsed()).messageAreas.get(0).arrowY));

    assertFalse(editing.hasPendingMessage());
    assertEquals(0, host.reportedCount());
  }

  /** The user can still change their mind: letting go away from the bar makes no message. */
  @Test
  void releaseAwayFromBarCancels() throws SequenceDiagramParseException {
    editing.toggleSpecialTool(SpecialMessageTool.SELF);
    editing.startDrawing(middleOfBarB(), TOLERANCE);
    editing.dragTo(new Point2D.Double(700, 200));
    editing.endDrag();

    assertFalse(editing.hasPendingMessage());
    assertNotNull(editing.source());
    assertEquals(0, host.reportedCount());
  }
}

package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The one rule for returns which the editor keeps when one is made: it starts at a bar and ends at the bar which the call
 * left that started the bar. */
class SequenceReturnTargetTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final double A = 100;
  private static final double B = 240;
  private static final double C = 380;
  private static final String LIFELINES = "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(240)\n"
    + "  lifeline C (33333333) at(380)\n";
  /** A calls B at y=100: A has a short bar at the call, B a bar which stays open. A late message keeps the lifelines long. */
  private static final String CALL = "sequencediagram {\n" + LIFELINES
    + "  message (aaaaaaa1) y=100 11111111 -> 22222222 \"call\"\n"
    + "  async (aaaaaaa2) y=400 11111111 -> 33333333 \"late\"\n"
    + "  activation (ccccccc1) 11111111 from aaaaaaa1 to aaaaaaa1\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1\n}";
  /** The same, but another bar of A stands at y=200, where the return is going to end. */
  private static final String NESTED = CALL.replace("  activation (ccccccc1)",
    "  async (aaaaaaa3) y=200 33333333 -> 11111111 \"ping\"\n"
      + "  activation (ddddddd1) 11111111 from aaaaaaa3 to aaaaaaa3\n  activation (ccccccc1)");
  /** B is started by a found message: there is no bar a return could go back to. */
  private static final String FOUND = "sequencediagram {\n" + LIFELINES
    + "  async (aaaaaaa1) y=100 found -> 22222222 \"hello\"\n"
    + "  async (aaaaaaa2) y=400 11111111 -> 33333333 \"late\"\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1\n}";

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private static SequenceDiagramEditing drawReturn(String source, double fromX, double toX, double y) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    editing.toggleMessageTool(MessageKind_V001.RETURN);
    editing.startDrawing(at(fromX, y), 4);
    editing.dragTo(at(toX, y));
    editing.endDrag();
    return editing;
  }

  /** A return starts at a bar: a click on the bare lifeline starts nothing. */
  @Test
  void returnStartsAtABar() throws Exception {
    assertTrue(drawReturn(CALL, B, A, 200).hasPendingMessage());
    assertFalse(drawReturn(CALL, C, A, 200).hasPendingMessage());
  }

  /** A return ends at the bar its call left, so only the lifeline of that bar is a target. */
  @Test
  void returnEndsAtTheLifelineOfItsCall() throws Exception {
    assertTrue(drawReturn(CALL, B, A, 200).hasPendingMessage());
    assertFalse(drawReturn(CALL, B, C, 200).hasPendingMessage());
  }

  /** If the call was a found message there is no bar to go back to: no return can be made. */
  @Test
  void noReturnToAFoundMessage() throws Exception {
    assertFalse(drawReturn(FOUND, B, A, 200).hasPendingMessage());
  }

  /** The bar at the end of the return is stretched down to it, and the return says that it hangs at that bar. */
  @Test
  void barReachesDownToTheReturn() throws Exception {
    SequenceDiagramEditing editing = drawReturn(CALL, B, A, 300);
    editing.completeMessage("ok");

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    MessageModel_V001 ret = model.messages().stream().filter(m -> m.kind == MessageKind_V001.RETURN).findFirst().orElseThrow();
    ActivationModel_V001 callBar = model.activations().stream().filter(a -> "ccccccc1".equals(a.id)).findFirst().orElseThrow();
    ActivationArea area = new RecordingSequenceEditorHost(CALL).renderer().laidOut(model).areaOf(callBar);
    assertEquals("ccccccc1", ret.toActivationId);
    assertEquals(ret.id, callBar.toId);
    assertTrue(area.bar.getMaxY() >= 300);
  }

  /** Another bar which stands at the end of the return doesn't take it: the return belongs to the bar of its call. */
  @Test
  void returnHangsAtItsCallNotAtANestedBar() throws Exception {
    SequenceDiagramEditing editing = drawReturn(NESTED, B, A, 300);
    editing.completeMessage("ok");

    SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(editing.source());
    MessageModel_V001 ret = model.messages().stream().filter(m -> m.kind == MessageKind_V001.RETURN).findFirst().orElseThrow();
    assertEquals("ccccccc1", ret.toActivationId);
  }
}

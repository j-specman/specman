package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** An asynchronous self message starts no bar and comes back to the bar it left: the bar reaches the arrowhead of its loop. */
class SequenceAsyncSelfMessageTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  private static final String AUDIT = "sequencediagram {\n"
    + "  lifeline A (11111111) at(100)\n  lifeline B (22222222) at(400)\n"
    + "  message (aaaaaaa1) y=50 11111111 -> 22222222 \"request\" arrives(bbbbbbb1)\n"
    + "  async (aaaaaaa8) y=150 22222222 -> 22222222 \"audit\" leaves(bbbbbbb1) arrives(bbbbbbb1)\n"
    + "  return (aaaaaaa9) y=300 22222222 -> 11111111 \"response\" leaves(bbbbbbb1)\n"
    + "  activation (bbbbbbb1) 22222222 from aaaaaaa1 to aaaaaaa9\n}";

  /** The diagram "Self messages" of the user, with the async self message "audit" at the end of the main bar. */
  private static final String SELF_MESSAGES = "sequencediagram \"Self messages\" (04de91aa) {\n"
    + "    lifeline Client (11111111) at(60)\n    lifeline Service (22222222) at(260)\n"
    + "    lifeline Store (33333333) at(460)\n    lifeline kjhkjh (3164fd83) at(587)\n"
    + "    message (aaaaaaa1) y=51 11111111 -> 22222222 \"request\" arrives(bd40e086)\n"
    + "    message (aaaaaaa2) y=99 22222222 -> 22222222 \"validate\" leaves(bd40e086) arrives(1aa0e42c)\n"
    + "    message (aaaaaaa3) y=162 22222222 -> 22222222 \"normalize\" leaves(bd40e086) arrives(017cbe51)\n"
    + "    message (aaaaaaa4) y=262 22222222 -> 33333333 \"load\" leaves(bd40e086) arrives(5f50f663)\n"
    + "    message (f3a0fe5f) y=307 33333333 -> 33333333 \"self\" leaves(5f50f663) arrives(3df7369b)\n"
    + "    message (a568613c) y=408 22222222 -> 33333333 \"kjhgkjhg\" leaves(bd40e086) arrives(2ce51538)\n"
    + "    return (aaaaaaa6) y=446 33333333 -> 22222222 \"data\" leaves(5f50f663) arrives(bd40e086)\n"
    + "    message (aaaaaaa7) y=831 22222222 -> 22222222 \"merge\" leaves(bd40e086) arrives(9f6f43ce)\n"
    + "    async (aaaaaaa8) y=908 22222222 -> 22222222 \"audit\" leaves(bd40e086) arrives(bd40e086)\n"
    + "    return (aaaaaaa9) y=952 22222222 -> 11111111 \"response\" leaves(bd40e086)\n"
    + "    activation (bd40e086) 22222222 from aaaaaaa1 to aaaaaaa9 extend=20\n"
    + "    activation (1aa0e42c) 22222222 from aaaaaaa2 to aaaaaaa2\n"
    + "    activation (017cbe51) 22222222 from aaaaaaa3 to aaaaaaa3\n"
    + "    activation (5f50f663) 33333333 from aaaaaaa4 to aaaaaaa6\n"
    + "    activation (9f6f43ce) 22222222 from aaaaaaa7 to aaaaaaa7\n"
    + "    activation (3df7369b) 33333333 from f3a0fe5f to f3a0fe5f extend=26\n"
    + "    activation (2ce51538) 33333333 from a568613c to a568613c\n}\n";

  private RecordingSequenceEditorHost host;

  private SequenceDiagramEditing editingOf(String source) throws SequenceDiagramParseException {
    host = new RecordingSequenceEditorHost(source);
    return new SequenceDiagramEditing(source, host);
  }

  private SequenceDiagramLayout layoutOf(SequenceDiagramEditing editing) throws SequenceDiagramParseException {
    return host.renderer().laidOut(new SequenceDiagramParser_V001().parse(editing.source()));
  }

  /** The return which ends the bar is pulled up over the async self message, to every distance: the arrowhead of the
   * loop is always on the bar. */
  @Test
  void barReachesTheArrowheadOfTheLoopWhenTheReturnIsPulledAway() throws SequenceDiagramParseException {
    assertNoHangingEndsWhilePullingUp(AUDIT, 280);
  }

  /** The same in the diagram where the user found it: the return is pulled far up, over "audit", "merge" and the calls. */
  @Test
  void bigDiagramKeepsTheArrowheadOnTheBar() throws SequenceDiagramParseException {
    assertNoHangingEndsWhilePullingUp(SELF_MESSAGES, 900);
  }

  private void assertNoHangingEndsWhilePullingUp(String source, int farthest) throws SequenceDiagramParseException {
    for (double distance = 10; distance <= farthest; distance += 10) {
      SequenceDiagramEditing editing = editingOf(source);
      MessageArea area = layoutOf(editing).messageAreas.stream().filter(a -> "aaaaaaa9".equals(a.message.id))
        .findFirst().orElseThrow();
      Point2D pressed = new Point2D.Double(area.fromX + 0.2 * (area.toX - area.fromX), area.arrowY);
      editing.selectAt(pressed, TOLERANCE);
      editing.startDrag(pressed, TOLERANCE);

      editing.dragTo(new Point2D.Double(pressed.getX(), pressed.getY() - distance));
      editing.endDrag();
      assertEquals(List.of(), HangingEnds.of(layoutOf(editing)), "distance " + distance + "\n" + editing.source());
    }
  }
}

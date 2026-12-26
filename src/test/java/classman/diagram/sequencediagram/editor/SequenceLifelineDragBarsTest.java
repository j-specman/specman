package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A lifeline which is dragged so that the fragment gets wider over other lifelines pushes the messages there down: the
 * bars which they hang at go down with them. */
class SequenceLifelineDragBarsTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String SOURCE = """
    sequencediagram {
      lifeline eins (4edb8c85) at(83)
      lifeline zwei (4b2b8701) at(184)
      lifeline drei (f7ddd7e5) at(294)
      lifeline vier (80ecfb49) at(401)
      async (620b8070) y=106 f7ddd7e5 -> 80ecfb49 "kjkj" leaves(4340e9a2) arrives(3ce7477d)
      fragment (918fc3ea) y=133 group covers 4edb8c85 4b2b8701 left=41 right=26 {
        operand (70242603) height=77 {
          message (86b4af17) y=182 4edb8c85 -> 4b2b8701 "foo" leaves(1d9b4c48) arrives(c978b6ed)
        }
      }
      async (086b385b) y=140 f7ddd7e5 -> 80ecfb49 "www" leaves(4340e9a2) arrives(bdf86696)
      activation (1d9b4c48) 4edb8c85 from 86b4af17 to 86b4af17
      activation (c978b6ed) 4b2b8701 from 86b4af17 to 86b4af17
      activation (4340e9a2) f7ddd7e5 from 620b8070 to 620b8070 extend=31
      activation (3ce7477d) 80ecfb49 from 620b8070 to 620b8070
      activation (bdf86696) 80ecfb49 from 086b385b to 086b385b
    }
    """;
  private static final double HEAD_Y = 5;

  private static MessageArea areaOf(SequenceDiagramLayout layout, String text) {
    return layout.messageAreas.stream().filter(area -> text.equals(area.message.text)).findFirst().orElseThrow();
  }

  private static SequenceDiagramLayout laidOut(String source) throws SequenceDiagramParseException {
    return new RecordingSequenceEditorHost(source).renderer().laidOut(new SequenceDiagramParser_V001().parse(source));
  }

  /** Presses on the head of zwei and drags it to the right, in steps, to the x of the mouse at the end.
   * @return the editing after the drop */
  private static SequenceDiagramEditing dragZwei(double toX) throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(SOURCE, new RecordingSequenceEditorHost(SOURCE));
    Point2D pressed = new Point2D.Double(184, HEAD_Y);
    editing.selectAt(pressed);
    editing.startDrag(pressed);
    for (int step = 1; step <= 10; step++) {
      editing.dragTo(new Point2D.Double(184 + (toX - 184) * step / 10, HEAD_Y));
    }
    return editing;
  }

  /** Where the fragment gets wider over the lifelines of the message, the message is pushed below the box, and the bar
   * which it leaves reaches down to it. */
  @Test
  void barFollowsMessagePushedBelowTheFragment() throws SequenceDiagramParseException {
    double before = areaOf(laidOut(SOURCE), "www").arrowY;

    SequenceDiagramEditing editing = dragZwei(500);
    editing.endDrag();

    SequenceDiagramLayout layout = laidOut(editing.source());
    MessageArea www = areaOf(layout, "www");
    assertTrue(www.arrowY > before + 20, "the message was not pushed down");
    ActivationArea bar = layout.activationOf(www.message, true);
    assertNotNull(bar);
    assertTrue(bar.bar.getMaxY() >= www.arrowY, "the message hangs below the bar: " + bar.bar + " arrow " + www.arrowY);
  }

  /** The bar is already longer while the mouse is down, and the way back puts everything as it was. */
  @Test
  void wayBackRestoresTheBar() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = dragZwei(500);
    editing.dragTo(new Point2D.Double(184, HEAD_Y));
    editing.endDrag();

    SequenceDiagramLayout layout = laidOut(editing.source());
    SequenceDiagramLayout start = laidOut(SOURCE);
    assertEquals(start.activationOf(areaOf(start, "www").message, true).bar.getMaxY(),
      layout.activationOf(areaOf(layout, "www").message, true).bar.getMaxY(), 0.001);
  }
}

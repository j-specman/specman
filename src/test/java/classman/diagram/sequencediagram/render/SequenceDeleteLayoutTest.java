package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDeleteLayoutTest {
  private static final String THREE_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static List<SceneLine> diagonals(SequenceDiagramLayout layout) {
    return layout.scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.x1 != line.x2 && line.y1 != line.y2).toList();
  }

  /** The lifeline ends at the X, the others reach below the last message. */
  @Test
  void lifelineEndsAtTheCross() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "delete 11111111 -> 22222222\n"
        + "message 11111111 -> 33333333 \"later\"");

    double deleteY = layout.messageAreas.get(0).arrowY;
    assertEquals(deleteY, layout.lifelineAreas.get(1).lineBottom, 0.001);
    assertEquals(deleteY, layout.lifelineAreas.get(1).line.y2, 0.001);
    assertTrue(layout.lifelineAreas.get(0).lineBottom > layout.messageAreas.get(1).arrowY);
  }

  /** The X is centered on the lifeline and the arrow stops at its edge. */
  @Test
  void crossAtTheEndOfTheArrow() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "delete 11111111 -> 22222222");

    List<SceneLine> cross = diagonals(layout);
    double centerX = layout.lifelineAreas.get(1).centerX();
    assertEquals(2, cross.size());
    assertEquals(centerX, (cross.get(0).x1 + cross.get(0).x2) / 2, 0.001);
    assertEquals(centerX - SequenceDiagramStyle.END_CROSS_HALF, ((SceneLine) layout.messageAreas.get(0).line).x2, 0.001);
    assertEquals(false, ((SceneLine) layout.messageAreas.get(0).line).dashed);
  }

  /** A delete must be the last message which touches its lifeline. */
  @Test
  void messageAfterDelete() {
    assertThrows(IllegalArgumentException.class, () -> laidOut(THREE_LIFELINES
        + "delete 11111111 -> 22222222\nmessage 22222222 -> 33333333"));
    assertThrows(IllegalArgumentException.class, () -> laidOut(THREE_LIFELINES
        + "delete 11111111 -> 22222222\ndelete 33333333 -> 22222222"));
  }

  /** A lifeline can be constructed, used and destroyed. */
  @Test
  void createdAndDeleted() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "create 11111111 -> 22222222\n"
        + "message 22222222 -> 33333333\ndelete 33333333 -> 22222222");

    assertTrue(layout.lifelineAreas.get(1).head.getY() > 0);
    assertEquals(layout.messageAreas.get(2).arrowY, layout.lifelineAreas.get(1).lineBottom, 0.001);
  }
}

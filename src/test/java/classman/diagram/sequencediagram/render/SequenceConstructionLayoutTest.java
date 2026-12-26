package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceConstructionLayoutTest {
  private static final String THREE_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\nlifeline C (33333333)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private SequenceDiagramLayout laidOut(String elements) throws SequenceDiagramParseException {
    return layouter.laidOut(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static SceneLine arrow(Scene scene, int index) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.y1 == line.y2).toList().get(index);
  }

  private static Rectangle2D headOf(SequenceDiagramLayout layout, String name) {
    return layout.lifelineAreas.stream().filter(area -> area.lifeline.name.equals(name)).findFirst().get().head;
  }

  /** The head of a constructed lifeline stands lower, its middle at the height of the create arrow. */
  @Test
  void headAtTheArrow() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "message 11111111 -> 33333333 \"call\"\n"
        + "create 11111111 -> 22222222");

    Rectangle2D head = headOf(layout, "B");
    SceneLine create = arrow(layout.scene, 1);
    assertEquals(create.y1, head.getCenterY(), 0.001);
    assertTrue(head.getY() > 0);
    assertEquals(0, headOf(layout, "A").getY());
  }

  /** The create is dashed and ends at the side of the new head which faces its start. */
  @Test
  void endsAtTheNearSide() throws Exception {
    SequenceDiagramLayout fromLeft = laidOut(THREE_LIFELINES + "create 11111111 -> 22222222");
    SequenceDiagramLayout fromRight = laidOut(THREE_LIFELINES + "create 33333333 -> 22222222");

    Rectangle2D head = headOf(fromLeft, "B");
    SceneLine create = arrow(fromLeft.scene, 0);
    assertTrue(create.dashed);
    assertEquals(head.getMinX(), create.x2, 0.001);
    assertEquals(headOf(fromRight, "B").getMaxX(), arrow(fromRight.scene, 0).x2, 0.001);
  }

  /** The dashed line of a constructed lifeline starts below its head. */
  @Test
  void lineBelowTheHead() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "create 11111111 -> 22222222");

    SceneLine line = layout.areaOf(layout.lifelineAreas.get(1).lifeline).line;
    assertEquals(headOf(layout, "B").getMaxY(), line.y1, 0.001);
  }

  /** A message after the create doesn't run into the head, which reaches below the arrow. */
  @Test
  void nextMessageBelowTheHead() throws Exception {
    SequenceDiagramLayout layout = laidOut(THREE_LIFELINES + "create 11111111 -> 22222222\n"
        + "message 11111111 -> 33333333 \"next\"");

    assertTrue(arrow(layout.scene, 1).y1 > headOf(layout, "B").getMaxY());
  }

  /** A create may only be the first message which touches its lifeline. */
  @Test
  void createNotFirst() {
    assertThrows(IllegalArgumentException.class, () -> laidOut(THREE_LIFELINES
        + "message 11111111 -> 22222222\ncreate 11111111 -> 22222222"));
  }

  /** A lifeline is constructed at most once. */
  @Test
  void createdTwice() {
    assertThrows(IllegalArgumentException.class, () -> laidOut(THREE_LIFELINES
        + "create 11111111 -> 22222222\ncreate 33333333 -> 22222222"));
  }

  /** A lifeline can't send before it is constructed. */
  @Test
  void sendingBeforeConstruction() {
    assertThrows(IllegalArgumentException.class, () -> laidOut(THREE_LIFELINES
        + "message 22222222 -> 11111111\ncreate 11111111 -> 22222222"));
  }
}

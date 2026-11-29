package classman.sequencediagram.render;

import classman.classdiagram.render.FixedTextMeasurer;
import classman.classdiagram.render.Scene;
import classman.classdiagram.render.SceneLine;
import classman.classdiagram.render.ScenePolyline;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDiagramLayouterTest {
  private static final String TWO_LIFELINES =
      "lifeline A (11111111)\nlifeline B (22222222)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter = new SequenceDiagramLayouter(new FixedTextMeasurer());

  private Scene layout(String elements) throws SequenceDiagramParseException {
    return layouter.layout(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static List<SceneLine> lifelineLines(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.x1 == line.x2).toList();
  }

  private static List<SceneLine> arrowLines(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.y1 == line.y2).toList();
  }

  /** A lifeline with a position stands with the middle of its head there. */
  @Test
  void placedLifeline() throws Exception {
    Scene scene = layout("lifeline A (11111111) at(200)");

    assertEquals(200, lifelineLines(scene).get(0).x1);
  }

  /** Lifelines without position stand side by side, with the gap between the heads. */
  @Test
  void unplacedLifelines() throws Exception {
    Scene scene = layout(TWO_LIFELINES);

    assertEquals(40, lifelineLines(scene).get(0).x1);
    assertEquals(180, lifelineLines(scene).get(1).x1);
  }

  /** The arrow of a message leads from the middle of one lifeline to the middle of the other, with the head at the end. */
  @Test
  void messageArrow() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\"");

    SceneLine line = arrowLines(scene).get(0);
    assertEquals(40, line.x1);
    assertEquals(180, line.x2);
    ScenePolyline head = scene.elements.stream().filter(ScenePolyline.class::isInstance)
        .map(ScenePolyline.class::cast).findFirst().orElseThrow();
    assertEquals(180, head.xs[1]);
  }

  /** The messages stand below each other in source order, and a return is dashed. */
  @Test
  void messagesInOrder() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222\nreturn 22222222 -> 11111111");

    List<SceneLine> arrows = arrowLines(scene);
    assertTrue(arrows.get(0).y1 < arrows.get(1).y1);
    assertEquals(false, arrows.get(0).dashed);
    assertEquals(true, arrows.get(1).dashed);
  }

  /** A message which refers to an ID that no lifeline has can't be laid out. */
  @Test
  void unknownLifeline() {
    assertThrows(IllegalArgumentException.class,
        () -> layout(TWO_LIFELINES + "message 11111111 -> 33333333"));
  }

  /** A message from a lifeline to itself isn't supported yet. */
  @Test
  void selfCall() {
    assertThrows(IllegalArgumentException.class,
        () -> layout(TWO_LIFELINES + "message 11111111 -> 11111111"));
  }
}

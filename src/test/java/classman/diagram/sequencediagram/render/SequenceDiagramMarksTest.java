package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.HIGHLIGHT_MARGIN;
import static classman.diagram.common.render.DiagramStyle.STRIKE_WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceDiagramMarksTest {
  private static final String STRONG = "#ff0000";
  private static final String TWO_LIFELINES = "lifeline A (11111111)\nlifeline B (22222222)\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();
  private final SequenceDiagramLayouter layouter =
      new SequenceDiagramLayouter(new FixedTextMeasurer(), changeSet -> STRONG);

  private Scene layout(String elements) throws SequenceDiagramParseException {
    return layouter.layout(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static List<SceneRectangle> rectangles(Scene scene) {
    return scene.elements.stream().filter(SceneRectangle.class::isInstance).map(SceneRectangle.class::cast).toList();
  }

  private static List<SceneRectangle> highlights(Scene scene) {
    return rectangles(scene).stream().filter(rectangle -> STRONG.equals(rectangle.fill)).toList();
  }

  private static List<SceneRectangle> frames(Scene scene) {
    return rectangles(scene).stream().filter(rectangle -> rectangle.strokeWidth == FRAME_STROKE_WIDTH).toList();
  }

  /** An added lifeline gets a frame, which the scene covers. */
  @Test
  void addedLifelineFrame() throws Exception {
    Scene scene = layout("lifeline A (11111111) change(added, yellow)");

    assertEquals(1, frames(scene).size());
    assertTrue(scene.y < 0);
  }

  /** The mark of a changed type covers the type and not the colon in front of it. */
  @Test
  void changedTypeHighlight() throws Exception {
    Scene scene = layout("lifeline A (11111111) : Type was(yellow, X)");

    SceneText type = scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast)
        .filter(text -> text.text.equals("Type")).findFirst().orElseThrow();
    assertEquals(type.left() - HIGHLIGHT_MARGIN, highlights(scene).get(0).x);
  }

  /** A removed type shows the type it had, with a background and struck through, instead of showing nothing. */
  @Test
  void removedTypeStaysVisible() throws Exception {
    Scene scene = layout("lifeline A (11111111) : \"\" was(yellow, Person)");

    SceneText type = scene.elements.stream().filter(SceneText.class::isInstance).map(SceneText.class::cast)
        .filter(text -> text.text.equals("Person")).findFirst().orElseThrow();
    assertEquals(1, highlights(scene).size());
    assertEquals(type.left() - HIGHLIGHT_MARGIN, highlights(scene).get(0).x);
    assertEquals(1, strikes(scene).size());
  }

  /** A removed lifeline has its name struck through. */
  @Test
  void removedLifelineStrike() throws Exception {
    Scene scene = layout("lifeline A (11111111) change(removed, yellow)");

    assertEquals(1, strikes(scene).size());
  }

  /** The text of a message which a change set changed gets a background. */
  @Test
  void changedMessageText() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"new\" was(yellow, old)");

    assertEquals(1, highlights(scene).size());
  }

  /** A removed message has its text struck through and a cross on its arrow, an added one has neither. */
  @Test
  void removedMessageCross() throws Exception {
    Scene removed = layout(TWO_LIFELINES + "message change(removed, yellow) 11111111 -> 22222222 \"go\"");
    Scene added = layout(TWO_LIFELINES + "message change(added, yellow) 11111111 -> 22222222 \"go\"");

    assertEquals(3, strikes(removed).size());
    assertEquals(0, strikes(added).size());
  }

  /** The strike through a text and the two lines of a cross, all of them in the strike style. */
  private static List<SceneLine> strikes(Scene scene) {
    return scene.elements.stream().filter(SceneLine.class::isInstance).map(SceneLine.class::cast)
        .filter(line -> line.strokeWidth == STRIKE_WIDTH || line.strokeWidth == 2 * STRIKE_WIDTH).toList();
  }

  /** Unmarked elements have no highlight and no frame. */
  @Test
  void unmarkedDiagram() throws Exception {
    Scene scene = layout(TWO_LIFELINES + "message 11111111 -> 22222222 \"go\"");

    assertTrue(highlights(scene).isEmpty());
    assertTrue(frames(scene).isEmpty());
  }
}

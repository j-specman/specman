package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.FixedTextMeasurer;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The boxes of a sequence diagram lie below everything else, whatever their place in the source is. */
class SeqBoxLayoutTest {
  private static final String LIFELINES =
    "lifeline Alpha (aaaaaaaa) at(60)\nlifeline Beta (bbbbbbbb) at(260)\nmessage aaaaaaaa -> bbbbbbbb \"call\"\n";

  private final SequenceDiagramParser_V001 parser = new SequenceDiagramParser_V001();

  private Scene scene(String elements) throws SequenceDiagramParseException {
    return new SequenceDiagramLayouter(new FixedTextMeasurer(), ChangeColors.NONE)
      .layout(parser.parse("sequencediagram {\n" + elements + "\n}"));
  }

  private static int indexOfText(Scene scene, String text) {
    for (int index = 0; index < scene.elements.size(); index++) {
      if (scene.elements.get(index) instanceof SceneText drawn && drawn.text.equals(text)) {
        return index;
      }
    }
    throw new AssertionError("No text " + text + " in the scene");
  }

  /** A box which stands after the lifelines and the message in the source is still drawn below all of them. */
  @Test
  void belowLifelinesAndMessagesWhereverItStands() throws SequenceDiagramParseException {
    Scene scene = scene(LIFELINES + "box at(0, 0) size(400, 200) style(fill=\"#e8f0ff\") \"Billing\"");

    SceneRectangle fill = scene.elements.stream().filter(SceneRectangle.class::isInstance)
      .map(SceneRectangle.class::cast).filter(r -> "#e8f0ff".equals(r.fill)).findFirst().orElseThrow();
    assertEquals(0, scene.elements.indexOf(fill));
    assertTrue(indexOfText(scene, "Billing") < indexOfText(scene, "Alpha"));
    assertTrue(indexOfText(scene, "Billing") < indexOfText(scene, "call"));
  }

  /** Of two boxes the later one is on top. */
  @Test
  void laterBoxOnTop() throws SequenceDiagramParseException {
    Scene scene = scene("box at(0, 0) size(100, 100) \"first\"\nbox at(50, 50) size(100, 100) \"second\"");

    assertTrue(indexOfText(scene, "first") < indexOfText(scene, "second"));
  }

  /** A box between the lifelines in the source changes nothing about their place. */
  @Test
  void boxIsNoPartOfTheLayout() throws SequenceDiagramParseException {
    Scene plain = scene(LIFELINES);
    Scene withBox = scene("lifeline Alpha (aaaaaaaa) at(60)\nbox at(0, 0) size(900, 500)\n"
      + "lifeline Beta (bbbbbbbb) at(260)\nmessage aaaaaaaa -> bbbbbbbb \"call\"\n");

    assertEquals(plain.elements.size() + 1, withBox.elements.size());
    assertEquals(plain.y, withBox.y, 0.001);
    assertTrue(withBox.width > plain.width);
  }

  /** The area of the scene covers a box which lies away from everything else. */
  @Test
  void sceneCoversBox() throws SequenceDiagramParseException {
    Scene scene = scene(LIFELINES + "box at(700, 600) size(100, 50)");

    assertEquals(800, scene.x + scene.width, 0.001);
    assertEquals(650, scene.y + scene.height, 0.001);
  }

  /** The mark of an added box is drawn with the box, below the lifelines. */
  @Test
  void changeMarkBelowLifelines() throws SequenceDiagramParseException {
    int plain = scene(LIFELINES + "box at(0, 0) size(400, 200) \"B\"").elements.size();
    Scene scene = scene(LIFELINES + "box change(added, yellow) at(0, 0) size(400, 200) \"B\"");

    assertTrue(scene.elements.size() > plain);
    assertTrue(indexOfText(scene, "B") < indexOfText(scene, "Alpha"));
  }

  /** A diagram of nothing but a box is drawn. */
  @Test
  void boxAlone() throws SequenceDiagramParseException {
    Scene scene = scene("box at(10, 20) size(100, 50)");

    assertEquals(10, scene.x, 0.001);
    assertEquals(20, scene.y, 0.001);
    assertEquals(100, scene.width, 0.001);
  }
}

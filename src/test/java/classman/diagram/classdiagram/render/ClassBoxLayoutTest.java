package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.classdiagram.render.SceneTestHelper.all;
import static classman.diagram.classdiagram.render.SceneTestHelper.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The boxes of a class diagram lie below everything else, whatever their place in the source is. */
class ClassBoxLayoutTest {
  private static final String CLASS = "class A (aaaaaaaa) at(60, 60) width=100\n";

  private static int indexOfText(ClassDiagramScene scene, String text) {
    for (int index = 0; index < scene.elements.size(); index++) {
      if (scene.elements.get(index) instanceof SceneText drawn && drawn.text.equals(text)) {
        return index;
      }
    }
    throw new AssertionError("No text " + text + " in the scene");
  }

  /** A box which stands after a class in the source is still drawn below the class and its text. */
  @Test
  void belowClassesWhereverItStands() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + "box at(0, 0) size(300, 200) style(fill=\"#e8f0ff\") \"Billing\"");

    List<SceneRectangle> rectangles = all(scene, SceneRectangle.class);
    int boxIndex = scene.elements.indexOf(rectangles.stream().filter(r -> "#e8f0ff".equals(r.fill)).findFirst().get());
    assertEquals(0, boxIndex);
    assertTrue(indexOfText(scene, "Billing") < indexOfText(scene, "A"));
  }

  /** Of two boxes the later one is on top. */
  @Test
  void laterBoxOnTop() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout("box at(0, 0) size(100, 100) \"first\"\nbox at(50, 50) size(100, 100) \"second\"");

    assertTrue(indexOfText(scene, "first") < indexOfText(scene, "second"));
  }

  /** The area of the scene covers a box which lies away from everything else. */
  @Test
  void sceneCoversBox() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + "box at(400, 300) size(100, 50)");

    assertEquals(500, scene.x + scene.width, 0.001);
    assertEquals(350, scene.y + scene.height, 0.001);
  }

  /** The mark of an added box is drawn with the box, below the classes. */
  @Test
  void changeMarkBelowClasses() throws ClassDiagramParseException {
    int plain = layout(CLASS + "box at(0, 0) size(300, 200) \"B\"").elements.size();
    ClassDiagramScene scene = layout(CLASS + "box change(added, yellow) at(0, 0) size(300, 200) \"B\"");

    assertTrue(scene.elements.size() > plain);
    assertTrue(indexOfText(scene, "B") < indexOfText(scene, "A"));
  }

  /** A diagram of nothing but a box is drawn. */
  @Test
  void boxAlone() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout("box at(10, 20) size(100, 50)");

    assertEquals(10, scene.x, 0.001);
    assertEquals(20, scene.y, 0.001);
    assertEquals(100, scene.width, 0.001);
  }
}

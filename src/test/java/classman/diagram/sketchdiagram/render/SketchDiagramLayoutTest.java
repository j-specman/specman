package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneSvgWriter;
import classman.diagram.common.render.ScenePolyline;
import org.junit.jupiter.api.Test;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SketchDiagramLayoutTest {

  private static int indexOf(Scene scene, Class<? extends AbstractSceneElement> type, int number) {
    int found = 0;
    for (int i = 0; i < scene.elements.size(); i++) {
      if (type.isInstance(scene.elements.get(i)) && found++ == number) {
        return i;
      }
    }
    throw new AssertionError("No " + type.getSimpleName() + " number " + number);
  }

  /** The elements are drawn in the order of the source: a line lies above the box before it and below the one after it. */
  @Test
  void sourceOrderIsDrawingOrder() throws Exception {
    Scene scene = layout("box at(0, 0) width=100\nline from (0, 0) to (50, 50)\nbox at(40, 40) width=100").scene;

    int firstBox = indexOf(scene, SceneRectangle.class, 0);
    int line = indexOf(scene, ScenePolyline.class, 0);
    int secondBox = indexOf(scene, SceneRectangle.class, 1);
    assertTrue(firstBox < line && line < secondBox);
  }

  /** A group draws its members, in place, and nothing of its own. */
  @Test
  void groupDrawsMembers() throws Exception {
    SketchDiagramLayout layout = layout("box at(0, 0) width=10\ngroup {\n box at(20, 0) width=10\n"
      + " group { text at(40, 0) width=10 \"x\" }\n}");

    assertEquals(3, layout.shapes.size());
    assertEquals(2, all(layout.scene, SceneRectangle.class).size());
  }

  /** The scene covers all shapes and lines, and starts where the topmost and leftmost one starts. */
  @Test
  void sceneCoversEverything() throws Exception {
    Scene scene = layout("box at(10, 20) width=100 \"Hi\"\nbox at(200, 300) width=50 \"Hi\"\nline from (5, 8) to (6, 9)").scene;

    assertEquals(5, scene.x);
    assertEquals(8, scene.y);
    assertEquals(250 - 5, scene.width);
    assertEquals(328 - 8, scene.height);
  }

  /** A diagram without elements has an empty scene. */
  @Test
  void emptyDiagram() throws Exception {
    Scene scene = layout("").scene;

    assertEquals(0, scene.width);
    assertEquals(0, scene.height);
    assertTrue(scene.elements.isEmpty());
  }

  /** Two elements with the same ID are an error which says the ID. */
  @Test
  void doubleId() {
    IllegalArgumentException problem = assertThrows(IllegalArgumentException.class,
      () -> layout("box (a0000001) at(0, 0) width=10\nbox (a0000001) at(0, 0) width=10"));

    assertTrue(problem.getMessage().contains("a0000001"), problem.getMessage());
  }

  /** A line glued to an ID which nothing has is an error. */
  @Test
  void gluedToNothing() {
    IllegalArgumentException problem = assertThrows(IllegalArgumentException.class,
      () -> layout("line (a0000002) from d0000001 to (5, 5)"));

    assertTrue(problem.getMessage().contains("d0000001"), problem.getMessage());
  }

  /** A line can't be glued to a group or to a line which isn't closed. */
  @Test
  void gluedToNoShape() {
    assertThrows(IllegalArgumentException.class,
      () -> layout("group (a0000001) { box at(0, 0) width=10 }\nline from a0000001 to (5, 5)"));
    assertThrows(IllegalArgumentException.class,
      () -> layout("line (a0000001) from (0, 0) to (1, 1)\nline from a0000001 to (5, 5)"));
  }

  /** The scene of every kind of element can be written as SVG. */
  @Test
  void svgOfAllKinds() throws Exception {
    Scene scene = layout("box at(0, 0) width=50 radius=5 \"A\"\nellipse at(60, 0) width=50 \"B\"\ntext at(0, 50) width=50 \"C\"\n"
      + "line from (0, 0) to (50, 50) arrows(end) line(dashed)\nline from (0, 90) via (30, 90) (15, 120) to (0, 90)").scene;
    String svg = new SceneSvgWriter().write(scene);

    assertTrue(svg.contains("<rect ") && svg.contains("rx=\"5\""), svg);
    assertTrue(svg.contains("<ellipse "), svg);
    assertTrue(svg.contains("<polyline ") && svg.contains("stroke-dasharray"), svg);
    assertTrue(svg.contains("<polygon "), svg);
    assertTrue(svg.contains(">A</text>") && svg.contains(">C</text>"), svg);
  }
}

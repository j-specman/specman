package classman.sketchdiagram.render;

import classman.common.render.SceneEllipse;
import classman.common.render.SceneLine;
import classman.common.render.SceneRectangle;
import classman.common.render.ScenePolygon;
import classman.common.render.ScenePolyline;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The change set yellow has the color #ffff00. */
class SketchChangeMarkLayoutTest {
  private static final String YELLOW = "#ffff00";

  private static List<SceneRectangle> yellowRectangles(SketchDiagramLayout layout) {
    return all(layout.scene, SceneRectangle.class).stream().filter(rectangle -> YELLOW.equals(rectangle.fill)).toList();
  }

  /** An added box has a thick frame in the color of its change set below its outline. */
  @Test
  void addedBoxFrame() throws Exception {
    List<SceneRectangle> rectangles = all(layout("box change(added, yellow) at(10, 10) width=100 radius=5 \"A\"")
      .scene, SceneRectangle.class);

    assertEquals(2, rectangles.size());
    assertEquals(YELLOW, rectangles.get(0).stroke);
    assertEquals(12, rectangles.get(0).strokeWidth);
    assertEquals(10, rectangles.get(0).x);
    assertEquals(5, rectangles.get(0).cornerRadius);
    assertEquals("#000000", rectangles.get(1).stroke);
  }

  /** The frame of an added ellipse is an ellipse, that of a text field lies outside of its text. */
  @Test
  void addedEllipseAndTextFrame() throws Exception {
    List<SceneEllipse> ellipses = all(layout("ellipse change(added, yellow) at(0, 0) width=100").scene,
      SceneEllipse.class);
    List<SceneRectangle> frames = all(layout("text change(added, yellow) at(0, 0) width=100 \"A\"").scene,
      SceneRectangle.class);

    assertEquals(YELLOW, ellipses.get(0).stroke);
    assertEquals(2, ellipses.size());
    assertEquals(1, frames.size());
    assertEquals(YELLOW, frames.get(0).stroke);
  }

  /** A removed box is veiled, its text gets the color of the change set behind it and a line through it. */
  @Test
  void removedBoxVeiled() throws Exception {
    SketchDiagramLayout layout = layout("box change(removed, yellow) at(0, 0) width=100 style(fill=\"#ff0000\") \"Old\"");
    List<SceneRectangle> rectangles = all(layout.scene, SceneRectangle.class);
    SceneRectangle body = rectangles.stream().filter(rectangle -> "#a0a0a0".equals(rectangle.stroke)).findFirst()
      .orElseThrow();

    assertEquals("#ff8080", body.fill);
    assertEquals(1, yellowRectangles(layout).size());
    assertEquals(1, all(layout.scene, SceneLine.class).size());
  }

  /** A changed text has a colored background behind it, the box itself has no mark. */
  @Test
  void changedTextHighlighted() throws Exception {
    SketchDiagramLayout layout = layout("box at(0, 0) width=100 \"New\" was(yellow, \"Old\")");

    assertEquals(1, yellowRectangles(layout).size());
    assertEquals(2, all(layout.scene, SceneRectangle.class).size());
  }

  /** An added line has a thick band in the color of its change set below it. */
  @Test
  void addedLineBand() throws Exception {
    List<ScenePolyline> polylines = all(layout("line change(added, yellow) from (0, 0) to (50, 0)").scene,
      ScenePolyline.class);

    assertEquals(2, polylines.size());
    assertEquals(YELLOW, polylines.get(0).stroke);
    assertEquals(9, polylines.get(0).strokeWidth);
  }

  /** A removed line is veiled and has a cross. */
  @Test
  void removedLineCross() throws Exception {
    SketchDiagramLayout layout = layout("line change(removed, yellow) from (0, 0) to (80, 0)");
    ScenePolyline line = all(layout.scene, ScenePolyline.class).get(1);

    assertEquals("#7a7a7a", line.stroke);
    assertEquals(2, all(layout.scene, SceneLine.class).size());
  }

  /** An added closed line has a frame around its outline. */
  @Test
  void addedClosedLineFrame() throws Exception {
    List<ScenePolygon> polygons = all(layout("line change(added, yellow) from (0, 0) via (50, 0) (25, 40) to (0, 0)")
      .scene, ScenePolygon.class);

    assertEquals(2, polygons.size());
    assertEquals(YELLOW, polygons.get(0).stroke);
    assertTrue(polygons.get(0).strokeWidth > 1);
  }
}

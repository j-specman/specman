package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.SceneEllipse;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.VectorImage;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The change set yellow has the color #ffff00. */
class SketchChangeMarkLayoutTest {
  private static final String YELLOW = "#ffff00";

  private static SceneRectangle markFrameOf(SketchDiagramLayout layout) {
    return all(layout.scene, SceneRectangle.class).stream().filter(rectangle -> YELLOW.equals(rectangle.stroke)).findFirst()
      .orElseThrow();
  }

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
    assertTrue(ellipses.get(0).keepsVisible);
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
    assertEquals(3, all(layout.scene, SceneLine.class).size());
  }

  /** A removed box or ellipse has a cross on its border, also without text, an added one has none. */
  @Test
  void removedShapesHaveCross() throws Exception {
    assertEquals(2, all(layout("box change(removed, yellow) at(0, 0) width=100").scene, SceneLine.class).size());
    assertEquals(2, all(layout("ellipse change(removed, yellow) at(0, 0) width=100").scene, SceneLine.class).size());
    assertEquals(0, all(layout("box change(added, yellow) at(0, 0) width=100").scene, SceneLine.class).size());
  }

  /** The mark of a shape lies below the lines, so that the tip of an arrow which ends at the shape is not covered. */
  @Test
  void shapeMarkLiesBelowEarlierLine() throws Exception {
    SketchDiagramLayout layout = layout("line from (0, 50) to (90, 50) arrows(end)\nbox change(removed, yellow) at(100, 20) width=100");
    List<AbstractSceneElement> elements = layout.scene.elements;
    int mark = elements.indexOf(markFrameOf(layout));
    int line = elements.indexOf(all(layout.scene, ScenePolyline.class).get(0));

    assertTrue(mark < line, "mark " + mark + " line " + line);
  }

  /** The mark of a shape lies above a shape below it, which could be a background that hides it otherwise. */
  @Test
  void shapeMarkLiesAboveBackground() throws Exception {
    SketchDiagramLayout layout = layout("box at(0, 0) size(300, 200) style(fill=\"#eeeeee\")\nbox change(added, yellow) at(50, 50) size(100, 50)");
    List<AbstractSceneElement> elements = layout.scene.elements;
    int background = elements.indexOf(all(layout.scene, SceneRectangle.class).stream()
      .filter(rectangle -> "#eeeeee".equals(rectangle.fill)).findFirst().orElseThrow());
    int mark = elements.indexOf(markFrameOf(layout));

    assertTrue(background < mark);
  }

  /** The band of a line lies below the lines which stand above shapes, too. */
  @Test
  void lineMarkLiesBelowEarlierLine() throws Exception {
    SketchDiagramLayout layout = layout("line from (0, 0) to (100, 0)\nline change(added, yellow) from (50, -20) to (50, 20)");
    List<ScenePolyline> polylines = all(layout.scene, ScenePolyline.class);

    assertEquals(YELLOW, polylines.get(0).stroke);
  }

  /** A removed icon is faded and has a horizontal stroke through its middle, black with the opacity of the faded icon, as thick as its size says: fine for a small icon, thicker for a large one. An added icon has neither. */
  @Test
  void removedIconFadedWithStroke() throws Exception {
    VectorImage image = VectorImage.of("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 10 10\"><rect width=\"10\" height=\"10\"/></svg>");
    StereotypeResolver host = name -> new StereotypeLook("", image);
    SketchDiagramLayout small = layout("icon change(removed, yellow) at(0, 0) size(24, 24) \"c\"", host);
    SketchDiagramLayout large = layout("icon change(removed, yellow) at(0, 0) size(96, 96) \"c\"", host);
    SketchDiagramLayout added = layout("icon change(added, yellow) at(0, 0) size(24, 24) \"c\"", host);

    assertTrue(all(small.scene, SceneVectorImage.class).get(0).opacity < 1);
    assertEquals(1, all(small.scene, SceneLine.class).size());
    SceneLine strike = all(small.scene, SceneLine.class).get(0);
    assertEquals(12, strike.y1, 1e-9);
    assertEquals(12, strike.y2, 1e-9);
    assertEquals(0, strike.x1, 1e-9);
    assertEquals(24, strike.x2, 1e-9);
    assertEquals("#00000066", strike.stroke);
    assertEquals(4 * all(small.scene, SceneLine.class).get(0).strokeWidth,
      all(large.scene, SceneLine.class).get(0).strokeWidth, 1e-9);
    assertEquals(1.0, all(added.scene, SceneVectorImage.class).get(0).opacity);
    assertEquals(0, all(added.scene, SceneLine.class).size());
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

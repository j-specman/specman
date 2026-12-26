package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.LinePattern;
import classman.diagram.common.render.ScenePolygon;
import classman.diagram.common.render.ScenePolyline;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Box A stands at (0, 0) and is 100 wide and 28 high, box B at (300, 0) like it, text "A" and "B". */
class SketchLineLayoutTest {
  private static final double DELTA = 0.01;
  private static final String TWO_BOXES = "box (a0000001) at(0, 0) width=100 \"A\"\n"
    + "box (b0000001) at(300, 0) width=100 \"B\"\n";

  private static LineLayout lineOf(String line) throws Exception {
    return layout(TWO_BOXES + line).lines.get(0);
  }

  private static void assertPoint(double x, double y, Point2D.Double point) {
    assertEquals(x, point.x, DELTA);
    assertEquals(y, point.y, DELTA);
  }

  /** A line with free ends runs over its waypoints. */
  @Test
  void freeEnds() throws Exception {
    LineLayout line = lineOf("line from (10, 100) via (50, 120) (80, 90) to (200, 100)");

    assertEquals(4, line.path.size());
    assertPoint(10, 100, line.path.get(0));
    assertPoint(80, 90, line.path.get(2));
    assertPoint(200, 100, line.path.get(3));
  }

  /** Two ends glued to the middle of shapes stand where the line between the middles crosses their borders. */
  @Test
  void gluedToMiddles() throws Exception {
    LineLayout line = lineOf("line from a0000001 to b0000001");

    assertPoint(100, 14, line.path.get(0));
    assertPoint(300, 14, line.path.get(1));
  }

  /** A glued end faces its first waypoint, and leaves the border where the line to the middle crosses it. */
  @Test
  void gluedFacesWaypoint() throws Exception {
    LineLayout line = lineOf("line from a0000001 via (150, 100) to (200, 100)");

    assertPoint(50 + 100 * 14.0 / 86, 28, line.path.get(0));
  }

  /** An end glued at a percent of the circumference stands there, whatever the line faces. */
  @Test
  void gluedAtPercent() throws Exception {
    LineLayout line = lineOf("line from a0000001@25% to b0000001@75%");

    assertPoint(100, 14, line.path.get(0));
    assertPoint(300, 14, line.path.get(1));
  }

  /** A line is glued to the shape as it is drawn: a box which grew with its text has its border lower. */
  @Test
  void followsGrownShape() throws Exception {
    LineLayout line = layout("box (a0000001) at(0, 0) size(60, 10) \"abc def ghi jkl\"\n"
      + "line from a0000001@50% to (30, 200)").lines.get(0);

    assertPoint(30, 4 * 20 + 8, line.path.get(0));
  }

  /** The arrowheads are open polylines at the ends of the line, as wide as the line. */
  @Test
  void arrowheads() throws Exception {
    SketchDiagramLayout none = layout("line from (0, 0) to (100, 0)");
    SketchDiagramLayout end = layout("line from (0, 0) to (100, 0) arrows(end) line(width=3)");
    SketchDiagramLayout both = layout("line from (0, 0) to (100, 0) arrows(start, end)");

    assertEquals(1, all(none.scene, ScenePolyline.class).size());
    assertEquals(2, all(end.scene, ScenePolyline.class).size());
    ScenePolyline arrowhead = all(end.scene, ScenePolyline.class).get(1);
    assertEquals(100, arrowhead.xs[1], DELTA);
    assertEquals(3, arrowhead.strokeWidth);
    assertEquals(3, all(both.scene, ScenePolyline.class).size());
  }

  /** A filled arrowhead is a solid triangle in the color of the line, a hollow one a triangle with a white inside. */
  @Test
  void filledAndHollowArrowheads() throws Exception {
    SketchDiagramLayout layout = layout("line from (0, 0) to (100, 0) arrows(start=filled, end=hollow)"
      + " style(linecolor=\"#cc0000\")");

    java.util.List<ScenePolygon> heads = all(layout.scene, ScenePolygon.class);
    assertEquals(2, heads.size());
    assertEquals("#cc0000", heads.get(0).fill);
    assertEquals(0, heads.get(0).xs[0], DELTA);
    assertEquals("#ffffff", heads.get(1).fill);
    assertEquals("#cc0000", heads.get(1).stroke);
    assertEquals(100, heads.get(1).xs[0], DELTA);
    assertEquals(1, all(layout.scene, ScenePolyline.class).size());
  }

  /** The size of an arrowhead is half the standard for small and one and a half times for large, at each end. */
  @Test
  void arrowheadSizes() throws Exception {
    ScenePolyline small = all(layout("line from (0, 0) to (100, 0) arrows(end small)").scene, ScenePolyline.class).get(1);
    ScenePolyline large = all(layout("line from (0, 0) to (100, 0) arrows(end large)").scene, ScenePolyline.class).get(1);
    java.util.List<ScenePolygon> mixed = all(layout("line from (0, 0) to (100, 0) arrows(start=filled small, end=filled large)")
      .scene, ScenePolygon.class);

    assertEquals(94, small.xs[0], DELTA);
    assertEquals(2.5, small.ys[0], DELTA);
    assertEquals(82, large.xs[0], DELTA);
    assertEquals(7.5, large.ys[0], DELTA);
    assertEquals(6, mixed.get(0).xs[1], DELTA);
    assertEquals(82, mixed.get(1).xs[1], DELTA);
  }

  /** The bounds of a line leave room for its largest arrowhead. */
  @Test
  void boundsHoldLargeArrowhead() throws Exception {
    SketchDiagramLayout small = layout("line from (0, 0) to (100, 0) arrows(end small)");
    SketchDiagramLayout large = layout("line from (0, 0) to (100, 0) arrows(end large)");

    assertTrue(large.scene.height > small.scene.height);
  }

  /** A line without length has no arrowheads, there is no direction. */
  @Test
  void noArrowheadWithoutLength() throws Exception {
    assertEquals(1, all(layout("line from (5, 5) to (5, 5) arrows(start, end)").scene, ScenePolyline.class).size());
  }

  /** The look of a line: color, width and pattern. */
  @Test
  void lineLook() throws Exception {
    ScenePolyline line = all(layout("line from (0, 0) to (9, 9) style(linecolor=\"#ff0000\") line(width=2, dotted)")
      .scene, ScenePolyline.class).get(0);

    assertEquals("#ff0000", line.stroke);
    assertEquals(2, line.strokeWidth);
    assertEquals(LinePattern.DOTTED, line.pattern);
  }

  /** A closed line is a filled polygon, without arrowheads and without a doubled corner. */
  @Test
  void closedLineIsPolygon() throws Exception {
    SketchDiagramLayout layout = layout("line from (0, 100) via (50, 100) (25, 150) to (0, 100) arrows(end)"
      + " style(fill=\"#ffe0e0\")");
    ScenePolygon polygon = all(layout.scene, ScenePolygon.class).get(0);

    assertEquals(3, polygon.xs.length);
    assertEquals("#ffe0e0", polygon.fill);
    assertTrue(all(layout.scene, ScenePolyline.class).isEmpty());
  }

  /** A line which isn't closed has no fill, however the style says. */
  @Test
  void openLineIsNoPolygon() throws Exception {
    SketchDiagramLayout layout = layout("line from (0, 0) via (9, 0) to (0, 0) style(fill=\"#ffe0e0\")");

    assertFalse(layout.lines.get(0).line.isClosed());
    assertTrue(all(layout.scene, ScenePolygon.class).isEmpty());
  }

  /** A closed line is a shape which other lines can be glued to. */
  @Test
  void gluedToClosedLine() throws Exception {
    SketchDiagramLayout layout = layout("line (c0000001) from (0, 100) via (50, 100) (25, 150) to (0, 100)\n"
      + "line from (200, 125) to c0000001");

    assertPoint(37.5, 125, layout.lines.get(1).path.get(1));
  }

  /** An end glued to an ellipse stands at its curved border. */
  @Test
  void gluedToEllipse() throws Exception {
    LineLayout line = layout("ellipse (e0000001) at(0, 0) size(100, 100)\nline from (300, 50) to e0000001").lines.get(0);

    assertPoint(100, 50, line.path.get(1));
  }
}

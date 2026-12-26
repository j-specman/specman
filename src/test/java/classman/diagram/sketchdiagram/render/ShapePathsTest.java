package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.PathGeometry;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShapePathsTest {
  private static final double DELTA = 0.01;

  /** A rectangle starts at the middle of its top side, runs clockwise, and ends where it started. */
  @Test
  void rectangleClockwiseFromTopMiddle() {
    List<Point2D.Double> path = ShapePaths.rectangle(new Rectangle2D.Double(10, 20, 100, 28), 0);

    assertEquals(new Point2D.Double(60, 20), path.get(0));
    assertEquals(new Point2D.Double(110, 20), path.get(1));
    assertEquals(new Point2D.Double(110, 48), path.get(2));
    assertEquals(path.get(0), path.get(path.size() - 1));
    assertEquals(2 * (100 + 28), PathGeometry.length(path), DELTA);
  }

  /** The percent of the circumference of a square: a quarter is its right side, half its bottom. */
  @Test
  void quartersOfSquare() {
    List<Point2D.Double> path = ShapePaths.rectangle(new Rectangle2D.Double(0, 0, 100, 100), 0);

    assertEquals(new Point2D.Double(100, 50), PathGeometry.pointAlong(path, 25));
    assertEquals(new Point2D.Double(50, 100), PathGeometry.pointAlong(path, 50));
    assertEquals(new Point2D.Double(0, 50), PathGeometry.pointAlong(path, 75));
  }

  /** Rounded corners make the way around shorter and keep the start. */
  @Test
  void roundedCornersShorter() {
    Rectangle2D.Double frame = new Rectangle2D.Double(0, 0, 100, 40);
    List<Point2D.Double> rounded = ShapePaths.rectangle(frame, 10);

    assertEquals(new Point2D.Double(50, 0), rounded.get(0));
    assertTrue(PathGeometry.length(rounded) < 280);
    assertEquals(280 - 4 * 20 + 4 * Math.PI * 10 / 2, PathGeometry.length(rounded), 0.5);
  }

  /** A radius which is larger than half of a side is cut to half. */
  @Test
  void radiusCutToHalfSide() {
    Rectangle2D.Double frame = new Rectangle2D.Double(0, 0, 40, 20);

    assertEquals(PathGeometry.length(ShapePaths.rectangle(frame, 10)),
      PathGeometry.length(ShapePaths.rectangle(frame, 1000)), DELTA);
  }

  /** A circle is as long as 2 pi r, and starts at its top. */
  @Test
  void circle() {
    List<Point2D.Double> path = ShapePaths.ellipse(new Rectangle2D.Double(0, 0, 100, 100));

    assertEquals(50, path.get(0).x, DELTA);
    assertEquals(0, path.get(0).y, DELTA);
    assertEquals(2 * Math.PI * 50, PathGeometry.length(path), 0.5);
    assertEquals(100, PathGeometry.pointAlong(path, 25).x, DELTA);
  }

  /** A quarter of the circumference of any ellipse ends at the middle of its right side, by symmetry. */
  @Test
  void quarterOfEllipse() {
    List<Point2D.Double> path = ShapePaths.ellipse(new Rectangle2D.Double(0, 0, 100, 30));

    assertEquals(100, PathGeometry.pointAlong(path, 25).x, DELTA);
    assertEquals(15, PathGeometry.pointAlong(path, 25).y, DELTA);
    assertEquals(30, PathGeometry.pointAlong(path, 50).y, DELTA);
  }
}

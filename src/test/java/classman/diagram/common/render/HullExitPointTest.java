package classman.diagram.common.render;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The point where a line leaves a shape which is made of several rectangles, like a link whose name is wider than its
 * icon. */
class HullExitPointTest {
  private static final double DELTA = 0.001;
  /** The icon on top, narrow, and below it the wider name, together 112 x 62. */
  private static final List<Rectangle2D.Double> HULL = List.of(
    new Rectangle2D.Double(40, 0, 32, 38), new Rectangle2D.Double(0, 38, 112, 24));
  private static final Rectangle2D.Double BOX = new Rectangle2D.Double(0, 0, 112, 62);

  private static void assertPoint(double x, double y, Point2D.Double actual) {
    assertEquals(x, actual.x, DELTA);
    assertEquals(y, actual.y, DELTA);
  }

  /** At the height of the icon the line leaves at the side of the icon, not at the side of the wide box. */
  @Test
  void sideAtIconHeight() {
    assertPoint(72, 31, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(1000, 31)));
    assertPoint(40, 31, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(-1000, 31)));
  }

  /** A line towards the lower corner leaves the icon at its bottom, goes on in the name and leaves at its side. */
  @Test
  void towardLowerCorner() {
    assertPoint(112, 62, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(112, 62)));
  }

  /** Straight up and down it leaves at the top and the bottom of the whole shape. */
  @Test
  void topAndBottom() {
    assertPoint(56, 62, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(56, 1000)));
    assertPoint(56, 0, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(56, -1000)));
  }

  /** A line which leaves the icon downwards goes on in the name and leaves there. */
  @Test
  void throughIconIntoName() {
    assertPoint(87, 62, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(1056, 1031)));
  }

  /** Aiming at the middle gives the middle. */
  @Test
  void aimAtMiddle() {
    assertPoint(56, 31, BoxGeometry.exitPoint(HULL, BOX, new Point2D.Double(56, 31)));
  }

  /** Without a hull the box counts, as before. */
  @Test
  void withoutHullTheBoxCounts() {
    assertPoint(112, 31, BoxGeometry.exitPoint(List.of(), BOX, new Point2D.Double(1000, 31)));
  }
}

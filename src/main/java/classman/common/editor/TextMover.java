package classman.common.editor;

import classman.common.model.v001.TextPlaceModel_V001;
import classman.common.render.PathGeometry;
import classman.common.render.PathSpot;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Works out where a text which is dragged along a line belongs. The text follows the mouse by the distance between where
 * it was grabbed and the middle of the text, so it doesn't jump. Its place is worked out from the point of the line
 * which is closest to the middle of the text, and the distance from the line; the text doesn't go left of or above the
 * top left corner of the diagram. A label snaps to the middle of the line if it comes close, so that it can be put back
 * there easily.
 */
public class TextMover {
  private static final int MIDDLE_PERCENT = 50;

  private final List<Point2D> path;
  private final Point2D pressedAt;
  private final Point2D textMiddle;
  private final double halfWidth;
  private final double halfHeight;

  /** @param path the points of the line the text belongs to
   * @param textArea where the text is when it is grabbed */
  public TextMover(List<Point2D> path, Point2D pressedAt, Rectangle2D textArea) {
    this.path = path;
    this.pressedAt = pressedAt;
    this.textMiddle = new Point2D.Double(textArea.getCenterX(), textArea.getCenterY());
    this.halfWidth = Math.ceil(textArea.getWidth()) / 2;
    this.halfHeight = Math.ceil(textArea.getHeight()) / 2;
  }

  /** @return the length of the line */
  public double length() {
    return PathGeometry.length(path);
  }

  /** @return where the line is closest to the middle of the text when the mouse is at the point */
  public PathSpot spotAt(Point2D at) {
    Point2D middle = new Point2D.Double(
      Math.max(halfWidth, textMiddle.getX() + at.getX() - pressedAt.getX()),
      Math.max(halfHeight, textMiddle.getY() + at.getY() - pressedAt.getY()));
    return PathGeometry.spotNear(path, middle);
  }

  /** @param snapTolerance how close to the middle of the line a label has to come to snap to it
   * @return the place of a label, which says the percent of the length of the line */
  public TextPlaceModel_V001 labelPlaceAt(Point2D at, double snapTolerance) {
    PathSpot spot = spotAt(at);
    return new TextPlaceModel_V001(percentAlong(spot.along, length(), snapTolerance), (int) Math.round(spot.across));
  }

  private static int percentAlong(double along, double length, double snapTolerance) {
    if (length == 0 || Math.abs(along - length / 2) <= snapTolerance) {
      return MIDDLE_PERCENT;
    }
    return (int) Math.max(0, Math.min(100, Math.round(along / length * 100)));
  }
}

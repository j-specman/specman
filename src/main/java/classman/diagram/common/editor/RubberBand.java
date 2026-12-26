package classman.diagram.common.editor;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The rectangle which the user pulls open on empty space to select the elements in it. It either replaces the
 * selection, or, if the user holds Ctrl, adds the elements in it to the ones which were selected when it was started. */
public class RubberBand<T> {
  private final Point2D start;
  private final List<T> keptElements;
  private Point2D end;

  /** A rectangle which replaces the selection. */
  public RubberBand(Point2D start) {
    this(start, null);
  }

  /** @param keptElements the elements which stay selected, null if the rectangle replaces the selection */
  public RubberBand(Point2D start, List<T> keptElements) {
    this.start = start;
    this.keptElements = keptElements;
    this.end = start;
  }

  public boolean isAdditive() { return keptElements != null; }

  /** @return the elements which stay selected when the rectangle is finished, empty if it replaces the selection */
  public List<T> keptElements() { return keptElements != null ? keptElements : List.of(); }

  public void to(Point2D point) { end = point; }

  /** @return the area between the point where the band started and the one where the mouse is, empty as long as the
   * mouse hasn't moved */
  public Rectangle2D rectangle() {
    Rectangle2D rectangle = new Rectangle2D.Double(start.getX(), start.getY(), 0, 0);
    rectangle.add(end);
    return rectangle;
  }

  public boolean hasMoved() { return !start.equals(end); }
}

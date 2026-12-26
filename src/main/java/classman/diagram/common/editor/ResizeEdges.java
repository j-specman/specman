package classman.diagram.common.editor;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Function;

/** Finds the side of a box where the width is changed. The one place which decides it, for all kinds of diagram, so that
 * the rule that a handle of the selected line wins over such a side can't be forgotten by one of them. */
public final class ResizeEdges {

  private ResizeEdges() {}

  /** @param selection the editing whose handles win over the sides
   * @param items the boxes in the order of drawing, the last one on top
   * @param areaOf the area of a box, null if it has none now and is skipped
   * @return the side of the box which the point is at: at most the tolerance away from the left or right side, along its
   * whole height. The box which is drawn on top wins. Null if the point is at none, or on a handle. */
  public static <T> ResizeEdge<T> at(HandleSelection selection, List<T> items, Function<T, Rectangle2D> areaOf,
                                     Point2D point, double tolerance) {
    if (selection.isOnHandle(point, tolerance)) {
      return null;
    }
    for (int i = items.size() - 1; i >= 0; i--) {
      Rectangle2D area = areaOf.apply(items.get(i));
      if (area == null || point.getY() < area.getMinY() || point.getY() > area.getMaxY()) {
        continue;
      }
      double toLeft = Math.abs(point.getX() - area.getMinX());
      double toRight = Math.abs(point.getX() - area.getMaxX());
      if (Math.min(toLeft, toRight) <= tolerance) {
        return new ResizeEdge<>(items.get(i), toLeft < toRight ? ResizeSide.LEFT : ResizeSide.RIGHT);
      }
    }
    return null;
  }
}

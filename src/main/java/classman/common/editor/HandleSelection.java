package classman.common.editor;

import java.awt.geom.Point2D;
import java.util.List;

/** An editing whose selected line shows handles. A handle is above everything below it: a press on it takes the
 * handle, whatever else is there. That includes the sides of boxes where the width is changed, so the finder of such
 * sides has to ask, see {@link ResizeEdges}. */
public interface HandleSelection {

  /** @return the points of the selected line where it starts, bends and ends, empty if no line is selected */
  List<Point2D> selectedHandles();

  /** @return the index in {@link #selectedHandles()} of the handle which is at most the tolerance away from the point,
   * the closest one if there are several, -1 if there is none */
  default int handleIndexAt(Point2D point, double tolerance) {
    return Handles.indexAt(selectedHandles(), point, tolerance);
  }

  /** @return true if the point is at most the tolerance away from a handle of the selected line */
  default boolean isOnHandle(Point2D point, double tolerance) {
    return handleIndexAt(point, tolerance) >= 0;
  }
}

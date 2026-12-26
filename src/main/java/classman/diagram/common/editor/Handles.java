package classman.diagram.common.editor;

import java.awt.geom.Point2D;
import java.util.List;

/** Finding the handle of a selected line which the mouse is on. */
public final class Handles {

  private Handles() {}

  /** @return the index of the handle which is at most the tolerance away from the point, the closest one if there are
   * several, the later one if two are equally close, -1 if there is none */
  public static int indexAt(List<Point2D> handles, Point2D point, double tolerance) {
    int closest = -1;
    double closestDistance = tolerance;
    for (int i = 0; i < handles.size(); i++) {
      double distance = handles.get(i).distance(point);
      if (distance <= closestDistance) {
        closest = i;
        closestDistance = distance;
      }
    }
    return closest;
  }
}

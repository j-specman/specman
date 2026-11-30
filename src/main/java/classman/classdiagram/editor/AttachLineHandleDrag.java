package classman.classdiagram.editor;

import classman.common.editor.AttachLineHandleMover;
import classman.common.editor.WaypointEndRepair;
import classman.common.model.v001.AttachLineModel_V001;
import classman.common.render.AttachTarget;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;

/** The dragging of one handle of an anchor line or association class link: a waypoint goes where the mouse takes it, the start slides along
 * the border of its box, the end slides along the border of the class the line leads to, or is hung onto another
 * class while the mouse is on it. If the line leads to an attribute or a relation, the end slides along the border
 * of the attribute or the line of the relation and stays on it. Everything but hanging the end onto a class is done by
 * {@link AttachLineHandleMover}. Cancelling takes the waypoints, the ends and the target back. */
class AttachLineHandleDrag extends Drag {
  private final RouteEditing routeEditing;
  private final AttachLineModel_V001 attachLine;
  private final AttachLineHandleMover mover;
  private final Map<String, Rectangle2D> reachableClasses;
  private final String ownClassId;
  private String hungOntoClassId;

  /** @param path the points of the anchor line as it is drawn at the start: the start, the waypoints, the end
   * @param handle the index of the dragged point in the path: 0 is the start, the last the end
   * @param reachableClasses the classes, by ID, which the end may be hung onto, in the order of drawing: all of them,
   * or only the one the line leads to if it can't be hung onto another class now
   * @param slideTarget the attribute or relation the line leads to, whose border or line the end slides along
   * without leaving it, null if the line leads to a class
   * @param ownTarget what the line leads to when the drag starts
   * @param endRepair keeps the ends next to a dragged waypoint out of their boxes */
  AttachLineHandleDrag(RouteEditing routeEditing, AttachLineModel_V001 attachLine, Rectangle2D boxArea, int handle, List<Point2D> path,
                   Point2D pressedAt, Map<String, Rectangle2D> reachableClasses, AttachTarget slideTarget,
                   AttachTarget ownTarget, WaypointEndRepair endRepair) {
    this.routeEditing = routeEditing;
    this.attachLine = attachLine;
    this.reachableClasses = reachableClasses;
    this.ownClassId = attachLine.targetId;
    this.hungOntoClassId = ownClassId;
    this.mover = new AttachLineHandleMover(attachLine, boxArea, handle, path, pressedAt, slideTarget, ownTarget,
      endRepair);
  }

  @Override
  boolean hasMoved() { return mover.hasMoved(); }

  /** @param tolerance how close the point has to come to the line of a neighbor to snap to it, and how close the
   * mouse has to come to another class to hang the end onto it */
  @Override
  void to(Point2D at, double tolerance) {
    Point2D target = mover.to(at, tolerance);
    if (mover.isEndWithoutSlideTarget()) {
      hungOntoClassId = classAt(at, tolerance);
      routeEditing.attachLineEnd(attachLine, hungOntoClassId, reachableClasses.get(hungOntoClassId), target);
    }
  }

  /** @return where the class is which the dragged end is hung onto now, if that is not the class the line
   * led to when the drag started, null otherwise */
  @Override
  Rectangle2D connectionTarget() {
    return hungOntoClassId.equals(ownClassId) ? null : reachableClasses.get(hungOntoClassId);
  }

  /** @return the ID of the class which is closest to the point, if the point is on it or at most the tolerance away
   * from it, otherwise the ID of the class the end hangs on now, so the end keeps the class it caught last */
  private String classAt(Point2D point, double tolerance) {
    String closest = ClassPicker.closest(reachableClasses, point, tolerance);
    return closest != null ? closest : hungOntoClassId;
  }

  @Override
  void cancel() {
    mover.cancel();
    attachLine.targetId = ownClassId;
    hungOntoClassId = ownClassId;
  }
}

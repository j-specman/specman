package classman.classdiagram.editor;

import classman.common.render.AnchorGeometry;
import classman.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.common.editor.PointSnapper;
import classman.common.editor.WaypointEndRepair;
import classman.common.model.v001.AnchorModel_V001;
import classman.common.model.v001.PositionModel_V001;
import classman.classdiagram.model.v001.RouteModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The dragging of one handle of a relation: a waypoint goes where the mouse takes it, an end slides along the border
 * of its class. The point follows the mouse by the distance between where the handle was grabbed and its center, so
 * it doesn't jump. It snaps to the line of its neighbors if it comes close, see {@link #snapped}, so that vertical and
 * horizontal lines are easy to get. An end which is joined to the dragged point by a vertical or horizontal part of
 * the line slides along its class with the point, so the part stays straight, see {@link StraightEnd}. An end is hung
 * onto another class while the mouse is on that class or close to it,
 * and stays on the class it caught last while the mouse is on none. An end next to a waypoint is fixed where the line
 * enters its class if the line to the waypoint would run through the class, see {@link WaypointEndRepair}. A relation
 * without a route gets one on the first move. Cancelling takes the route, the classes and the points back. */
class HandleDrag extends Drag {
  private final RouteEditing routeEditing;
  private final AbstractRelationModel_V001 relation;
  private final List<Point2D> path;
  private final int handle;
  private final Point2D pressedAt;
  private final Rectangle2D fromArea;
  private final Rectangle2D toArea;
  private final Map<String, Rectangle2D> reachableClasses;
  private final String ownClassId;
  private final WaypointEndRepair endRepair;
  private boolean moved;
  private List<StraightEnd> straightEnds = List.of();
  private RouteModel_V001 routeBefore;
  private AnchorModel_V001 startBefore;
  private AnchorModel_V001 endBefore;
  private String fromIdBefore;
  private String toIdBefore;
  private String hungOntoClassId;

  /** @param path the points of the line as it is drawn at the start, the handles are these points
   * @param handle the index of the dragged point in the path: 0 is the start, the last the end
   * @param fromArea where the source class is, toArea where the target class is
   * @param reachableClasses the classes, by ID, which the dragged end may be hung onto, in the order of drawing: all of
   * them, or only its own if the relation can't be hung onto another class now
   * @param endRepair keeps the ends next to a dragged waypoint out of their boxes */
  HandleDrag(RouteEditing routeEditing, AbstractRelationModel_V001 relation, List<Point2D> path, int handle,
             Point2D pressedAt, Rectangle2D fromArea, Rectangle2D toArea, Map<String, Rectangle2D> reachableClasses,
             WaypointEndRepair endRepair) {
    this.routeEditing = routeEditing;
    this.relation = relation;
    this.path = path;
    this.handle = handle;
    this.pressedAt = pressedAt;
    this.fromArea = fromArea;
    this.toArea = toArea;
    this.reachableClasses = reachableClasses;
    this.endRepair = endRepair;
    this.ownClassId = handle == 0 ? relation.fromId : relation.toId;
    this.hungOntoClassId = ownClassId;
  }

  @Override
  boolean hasMoved() { return moved; }

  /** @param tolerance how close the point has to come to the line of a neighbor to snap to it, and how close the
   * mouse has to come to another class to hang the end onto it */
  @Override
  void to(Point2D at, double tolerance) {
    if (!moved) {
      rememberState();
      routeEditing.ensureRoute(relation, path, fromArea, toArea);
      startBefore = relation.route.start;
      endBefore = relation.route.end;
      straightEnds = StraightEnd.following(path, handle, relation.route, fromArea, toArea);
      moved = true;
    }
    if (endRepair.isRepairing()) {
      routeEditing.slideStart(relation, startBefore);
      routeEditing.slideEnd(relation, endBefore);
    }
    Point2D grabbed = path.get(handle);
    Point2D target = PointSnapper.snapped(new Point2D.Double(grabbed.getX() + at.getX() - pressedAt.getX(),
      grabbed.getY() + at.getY() - pressedAt.getY()), neighbors(), tolerance);
    if (handle == 0) {
      hungOntoClassId = classAt(at, tolerance);
      routeEditing.attachStart(relation, hungOntoClassId, reachableClasses.get(hungOntoClassId), target);
    }
    else if (handle == path.size() - 1) {
      hungOntoClassId = classAt(at, tolerance);
      routeEditing.attachEnd(relation, hungOntoClassId, reachableClasses.get(hungOntoClassId), target);
    }
    else {
      routeEditing.moveWaypoint(relation, handle - 1, target);
    }
    Point2D placed = placedHandle();
    for (StraightEnd end : straightEnds) {
      end.follow(routeEditing, relation, placed);
    }
    if (endRepair.isRepairing()) {
      routeEditing.slideStart(relation, endRepair.start(relation.route.start, placed));
      routeEditing.slideEnd(relation, endRepair.end(relation.route.end, placed));
    }
  }

  /** @return where the dragged handle stands now: a waypoint where it was put, an end where it sits on its class */
  private Point2D placedHandle() {
    RouteModel_V001 route = relation.route;
    if (handle == 0) {
      return AnchorGeometry.sidePoint(reachableClasses.get(route.start.classId), route.start.side, route.start.offset);
    }
    if (handle == path.size() - 1) {
      return AnchorGeometry.sidePoint(reachableClasses.get(route.end.classId), route.end.side, route.end.offset);
    }
    PositionModel_V001 waypoint = route.waypoints.get(handle - 1);
    return new Point2D.Double(waypoint.x, waypoint.y);
  }

  /** @return where the class is which the dragged end is hung onto now, if that is not the class it was hung onto when
   * the drag started, null otherwise */
  @Override
  Rectangle2D connectionTarget() {
    boolean otherClass = !hungOntoClassId.equals(ownClassId);
    return otherClass ? reachableClasses.get(hungOntoClassId) : null;
  }

  private void rememberState() {
    routeBefore = routeEditing.copyOf(relation.route);
    fromIdBefore = relation.fromId;
    toIdBefore = relation.toId;
  }

  /** @return the ID of the class which is closest to the point, if the point is on it or at most the tolerance away
   * from it, the topmost one if several are equally close, otherwise the ID of the class the end hangs on now, so the
   * end keeps the class it caught last and doesn't jump back while the mouse is in the open */
  private String classAt(Point2D point, double tolerance) {
    String closest = ClassPicker.closest(reachableClasses, point, tolerance);
    return closest != null ? closest : hungOntoClassId;
  }

  /** The points before and after the dragged one in the line. They stay where they were while it is dragged. */
  private List<Point2D> neighbors() {
    List<Point2D> neighbors = new ArrayList<>();
    if (handle > 0) {
      neighbors.add(path.get(handle - 1));
    }
    if (handle < path.size() - 1) {
      neighbors.add(path.get(handle + 1));
    }
    return neighbors;
  }

  @Override
  void cancel() {
    if (moved) {
      relation.route = routeBefore;
      relation.fromId = fromIdBefore;
      relation.toId = toIdBefore;
      hungOntoClassId = ownClassId;
      moved = false;
    }
  }
}

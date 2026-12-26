package classman.diagram.classdiagram.editor;

import classman.diagram.common.render.AnchorGeometry;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.editor.AttachCandidate;
import classman.diagram.common.editor.EndHanging;
import classman.diagram.common.editor.PointSnapper;
import classman.diagram.common.editor.WaypointEndRepair;
import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.classdiagram.model.v001.RouteModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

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
  private final EndHanging hanging;
  private final WaypointEndRepair endRepair;
  private boolean moved;
  private List<StraightEnd> straightEnds = List.of();
  private RouteModel_V001 routeBefore;
  private AnchorModel_V001 startBefore;
  private AnchorModel_V001 endBefore;
  private String fromIdBefore;
  private String toIdBefore;

  /** @param path the points of the line as it is drawn at the start, the handles are these points
   * @param handle the index of the dragged point in the path: 0 is the start, the last the end
   * @param fromArea where the source class is, toArea where the target class is
   * @param hanging what the dragged end hangs on, and what it may be hung onto; null if a waypoint is dragged
   * @param endRepair keeps the ends next to a dragged waypoint out of their boxes */
  HandleDrag(RouteEditing routeEditing, AbstractRelationModel_V001 relation, List<Point2D> path, int handle,
             Point2D pressedAt, Rectangle2D fromArea, Rectangle2D toArea, EndHanging hanging,
             WaypointEndRepair endRepair) {
    this.routeEditing = routeEditing;
    this.relation = relation;
    this.path = path;
    this.handle = handle;
    this.pressedAt = pressedAt;
    this.fromArea = fromArea;
    this.toArea = toArea;
    this.hanging = hanging;
    this.endRepair = endRepair;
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
      AttachCandidate hungOnto = hanging.follow(at, tolerance);
      routeEditing.attachStart(relation, hungOnto.id(), hungOnto.target().box(), target);
    }
    else if (handle == path.size() - 1) {
      AttachCandidate hungOnto = hanging.follow(at, tolerance);
      routeEditing.attachEnd(relation, hungOnto.id(), hungOnto.target().box(), target);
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
      return AnchorGeometry.sidePoint(hanging.current().target().box(), route.start);
    }
    if (handle == path.size() - 1) {
      return AnchorGeometry.sidePoint(hanging.current().target().box(), route.end);
    }
    PositionModel_V001 waypoint = route.waypoints.get(handle - 1);
    return new Point2D.Double(waypoint.x, waypoint.y);
  }

  /** @return where the class or attribute is which the dragged end hangs on now, also the one it hung on when the drag
   * started, so that the user sees what he has to hit; null while a waypoint is dragged */
  @Override
  Rectangle2D connectionTarget() {
    return isEndDragged() ? hanging.current().frame() : null;
  }

  private boolean isEndDragged() {
    return handle == 0 || handle == path.size() - 1;
  }

  private void rememberState() {
    routeBefore = routeEditing.copyOf(relation.route);
    fromIdBefore = relation.fromId;
    toIdBefore = relation.toId;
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
      moved = false;
    }
    if (hanging != null) {
      hanging.putBack();
    }
  }
}

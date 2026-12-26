package classman.diagram.common.editor;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.render.SceneConnectionLine;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** What happens to the route of a dashed line when one of its handles is dragged: a waypoint goes where the mouse takes
 * it, the start slides along the border of its box, the end slides along the target the line leads to, or is hung onto
 * another target while the mouse is on one (see {@link AttachCandidatePicker}) and keeps the target it caught last when
 * the mouse is on none. The point follows the mouse by the distance between where the handle was grabbed and its
 * center, so it doesn't jump, and snaps to the line of its neighbors if it comes close. Cancelling takes the waypoints,
 * the ends and the target back. */
public class AttachLineHandleMover {
  private final AttachLineRouting routing = new AttachLineRouting();
  private final AttachLineModel_V001 attachLine;
  private final Rectangle2D boxArea;
  private final int handle;
  private final List<Point2D> path;
  private final Point2D pressedAt;
  private final AttachCandidate own;
  private final EndHanging hanging;
  private final WaypointEndRepair endRepair;
  private final boolean startIsComputed;
  private final boolean endIsComputed;
  private final String ownTargetId;
  private final List<PositionModel_V001> waypointsBefore;
  private final AnchorModel_V001 startBefore;
  private final AnchorModel_V001 endBefore;
  private boolean moved;

  /** @param boxArea where the box is which the line starts at
   * @param handle the index of the dragged point in the path: 0 is the start, the last the end
   * @param path the points of the line as it is drawn at the start: the start, the waypoints, the end
   * @param own what the line leads to when the drag starts
   * @param picker which target the end is hung onto while the mouse is on one
   * @param endRepair keeps the ends next to a dragged waypoint out of their boxes */
  public AttachLineHandleMover(AttachLineModel_V001 attachLine, Rectangle2D boxArea, int handle, List<Point2D> path,
                               Point2D pressedAt, AttachCandidate own, AttachCandidatePicker picker,
                               WaypointEndRepair endRepair) {
    this.attachLine = attachLine;
    this.boxArea = boxArea;
    this.handle = handle;
    this.path = path;
    this.pressedAt = pressedAt;
    this.own = own;
    this.hanging = new EndHanging(own, picker);
    this.endRepair = endRepair;
    this.startIsComputed = attachLine.start == null;
    this.endIsComputed = attachLine.end == null;
    this.ownTargetId = attachLine.targetId;
    this.waypointsBefore = new ArrayList<>(attachLine.waypoints);
    this.startBefore = attachLine.start;
    this.endBefore = attachLine.end;
  }

  /** @return true once the first move has changed the line */
  public boolean hasMoved() { return moved; }

  /** @return what the frame is to be drawn around while the end is dragged: the target it hangs on now, also the one it
   * hung on at the start, so that the user sees what he has to hit; null while another point is dragged or if the
   * target has no frame */
  public Rectangle2D connectionTarget() {
    return handle == path.size() - 1 ? hanging.current().frame() : null;
  }

  /** @return the line which is to be drawn thick while the end is dragged: the line it hangs on now, null while another
   * point is dragged or if the target is no line */
  public SceneConnectionLine connectionLine() {
    return handle == path.size() - 1 ? hanging.current().thickLine() : null;
  }

  /** Moves the dragged handle to where it is when the mouse is at the given point.
   * @param tolerance how close the point has to come to the line of a neighbor to snap to it, and how close the mouse
   * has to come to a target to hang the end onto it
   * @return the point the handle is at now, after snapping */
  public Point2D to(Point2D at, double tolerance) {
    moved = true;
    if (endRepair.isRepairing()) {
      attachLine.start = startBefore;
      attachLine.end = endBefore;
    }
    Point2D grabbed = path.get(handle);
    List<Double> neighborXs = new ArrayList<>();
    List<Double> neighborYs = new ArrayList<>();
    collectSnapCoordinates(neighborXs, neighborYs);
    Point2D target = PointSnapper.snapped(new Point2D.Double(grabbed.getX() + at.getX() - pressedAt.getX(),
      grabbed.getY() + at.getY() - pressedAt.getY()), neighborXs, neighborYs, tolerance);
    if (handle == 0) {
      routing.fixStart(attachLine, boxArea, target);
    }
    else if (handle == path.size() - 1) {
      AttachCandidate current = hanging.follow(at, tolerance);
      attachLine.targetId = current.id();
      attachLine.end = current.target().anchorNear(attachLine.targetId, target);
    }
    else {
      routing.moveWaypoint(attachLine, handle - 1, target);
      attachLine.start = endRepair.start(attachLine.start, target);
      attachLine.end = endRepair.end(attachLine.end, target);
    }
    return target;
  }

  /** Takes the waypoints and the ends back to where they were before the first move, and the IDs which were given. */
  public void cancel() {
    hanging.putBack();
    attachLine.waypoints.clear();
    attachLine.waypoints.addAll(waypointsBefore);
    attachLine.start = startBefore;
    attachLine.end = endBefore;
    attachLine.targetId = ownTargetId;
    moved = false;
  }

  /** The coordinates which the dragged point snaps to: those of the points before and after it in the line, which stay
   * where they were while it is dragged. An end of the line which isn't fixed doesn't stay: it moves with the dragged
   * point, so the point it was at when the drag started is nothing to snap to. What counts for such an end is where the
   * point has to be so that the line leaves its box, or meets the target, straight: the center of the box or of the
   * class, the middle of the height of an attribute. */
  private void collectSnapCoordinates(List<Double> xs, List<Double> ys) {
    if (handle > 0) {
      addSnapCoordinates(handle - 1, xs, ys);
    }
    if (handle < path.size() - 1) {
      addSnapCoordinates(handle + 1, xs, ys);
    }
  }

  private void addSnapCoordinates(int index, List<Double> xs, List<Double> ys) {
    Double x = path.get(index).getX();
    Double y = path.get(index).getY();
    if (index == 0 && startIsComputed) {
      x = boxArea.getCenterX();
      y = boxArea.getCenterY();
    }
    else if (index == path.size() - 1 && endIsComputed) {
      x = own.target().alignmentX();
      y = own.target().alignmentY();
    }
    if (x != null) {
      xs.add(x);
    }
    if (y != null) {
      ys.add(y);
    }
  }
}

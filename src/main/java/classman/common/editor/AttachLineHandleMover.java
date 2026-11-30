package classman.common.editor;

import classman.common.model.v001.AnchorModel_V001;
import classman.common.model.v001.AttachLineModel_V001;
import classman.common.model.v001.PositionModel_V001;
import classman.common.render.AttachTarget;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** What happens to the route of a dashed line when one of its handles is dragged: a waypoint goes where the mouse takes
 * it, the start slides along the border of its box, the end slides along the target the line leads to. The point
 * follows the mouse by the distance between where the handle was grabbed and its center, so it doesn't jump, and snaps
 * to the line of its neighbors if it comes close. Hanging the end onto another element is the business of the form of
 * diagram, see {@link #isEndWithoutSlideTarget()}. Cancelling takes the waypoints and the ends back. */
public class AttachLineHandleMover {
  private final AttachLineRouting routing = new AttachLineRouting();
  private final AttachLineModel_V001 attachLine;
  private final Rectangle2D boxArea;
  private final int handle;
  private final List<Point2D> path;
  private final Point2D pressedAt;
  private final AttachTarget slideTarget;
  private final AttachTarget ownTarget;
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
   * @param slideTarget what the line leads to, whose border or line the end slides along without leaving it, null if
   * the end can be hung onto something else
   * @param ownTarget what the line leads to when the drag starts
   * @param endRepair keeps the ends next to a dragged waypoint out of their boxes */
  public AttachLineHandleMover(AttachLineModel_V001 attachLine, Rectangle2D boxArea, int handle, List<Point2D> path,
                               Point2D pressedAt, AttachTarget slideTarget, AttachTarget ownTarget,
                               WaypointEndRepair endRepair) {
    this.attachLine = attachLine;
    this.boxArea = boxArea;
    this.handle = handle;
    this.path = path;
    this.pressedAt = pressedAt;
    this.slideTarget = slideTarget;
    this.ownTarget = ownTarget;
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

  /** @return true if the dragged handle is the end of a line which can be hung onto something else: the mover leaves
   * that end alone, the caller moves it */
  public boolean isEndWithoutSlideTarget() {
    return handle == path.size() - 1 && slideTarget == null;
  }

  /** Moves the dragged handle to where it is when the mouse is at the given point.
   * @param tolerance how close the point has to come to the line of a neighbor to snap to it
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
      if (slideTarget != null) {
        attachLine.end = slideTarget.anchorNear(ownTargetId, target);
      }
    }
    else {
      routing.moveWaypoint(attachLine, handle - 1, target);
      attachLine.start = endRepair.start(attachLine.start, target);
      attachLine.end = endRepair.end(attachLine.end, target);
    }
    return target;
  }

  /** Takes the waypoints and the ends back to where they were before the first move. */
  public void cancel() {
    attachLine.waypoints.clear();
    attachLine.waypoints.addAll(waypointsBefore);
    attachLine.start = startBefore;
    attachLine.end = endBefore;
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
      x = ownTarget.alignmentX();
      y = ownTarget.alignmentY();
    }
    if (x != null) {
      xs.add(x);
    }
    if (y != null) {
      ys.add(y);
    }
  }
}

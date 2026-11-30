package classman.common.editor;

import classman.common.model.v001.AnchorModel_V001;
import classman.common.model.v001.AttachLineModel_V001;
import classman.common.render.AnchorGeometry;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Changes the route of a dashed line from a box to its target: its waypoints and the fixed start. A route is no change
 * which a change set tracks, so nothing here is marked. */
public class AttachLineRouting {

  /** Removes a waypoint. Without waypoints the line is straight. */
  public void deleteWaypoint(AttachLineModel_V001 attachLine, int waypointIndex) {
    attachLine.waypoints.remove(waypointIndex);
  }

  /** Puts a new waypoint into the line, as the waypoint with the given index. */
  public void insertWaypoint(AttachLineModel_V001 attachLine, int waypointIndex, Point2D at) {
    attachLine.waypoints.add(waypointIndex, DiagramPositions.within(at));
  }

  public void moveWaypoint(AttachLineModel_V001 attachLine, int waypointIndex, Point2D to) {
    attachLine.waypoints.set(waypointIndex, DiagramPositions.within(to));
  }

  /** Fixes the start of the line at the point of the border of its box which is closest to the given point. */
  public void fixStart(AttachLineModel_V001 attachLine, Rectangle2D boxArea, Point2D to) {
    attachLine.start = AnchorGeometry.nearestAnchor(attachLine.startId, boxArea, to);
  }

  /** Lets the layout work out the start of the line again, where it leaves its box. */
  public void resetStart(AttachLineModel_V001 attachLine) {
    attachLine.start = null;
  }

  /** Lets the layout work out the end of the line again, where it meets its target. */
  public void resetEnd(AttachLineModel_V001 attachLine) {
    attachLine.end = null;
  }
}

package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.List;

/** Puts waypoints into a line and takes them out. */
final class LineWaypoints {
    /** A closed line is a shape of its own, it keeps at least these waypoints (with the start as a third corner, a
     * triangle). */
    static final int LEAST_WAYPOINTS_OF_CLOSED_LINE = 2;

    /** Puts a waypoint on the line where the point is, if the point is at most the tolerance away from the path. The line
     * keeps its shape, the waypoint lies on the segment the point is nearest to.
     * @param path the points of the line as it is drawn: start, waypoints, end
     * @return true if the line has a waypoint more */
    boolean insertAt(LineModel_V001 line, List<Point2D.Double> path, Point2D at, double tolerance) {
        int segment = -1;
        double nearest = tolerance;
        for (int index = 0; index < path.size() - 1; index++) {
            double distance = Line2D.ptSegDist(path.get(index).x, path.get(index).y, path.get(index + 1).x,
                path.get(index + 1).y, at.getX(), at.getY());
            if (distance <= nearest) {
                segment = index;
                nearest = distance;
            }
        }
        if (segment < 0) {
            return false;
        }
        Point2D onSegment = nearestPoint(path.get(segment), path.get(segment + 1), at);
        line.waypoints.add(segment, new PositionModel_V001((int) Math.round(onSegment.getX()),
            (int) Math.round(onSegment.getY())));
        return true;
    }

    private Point2D nearestPoint(Point2D from, Point2D to, Point2D point) {
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double length2 = dx * dx + dy * dy;
        double along = length2 == 0 ? 0 : ((point.getX() - from.getX()) * dx + (point.getY() - from.getY()) * dy) / length2;
        along = Math.max(0, Math.min(1, along));
        return new Point2D.Double(from.getX() + along * dx, from.getY() + along * dy);
    }

    /** Takes the waypoint out, which the line then goes straight past. A closed line keeps at least
     * {@link #LEAST_WAYPOINTS_OF_CLOSED_LINE} waypoints, so it stays closed.
     * @param waypointIndex the index in the waypoints of the line
     * @return true if the waypoint is gone */
    boolean delete(LineModel_V001 line, int waypointIndex) {
        if (line.isClosed() && line.waypoints.size() <= LEAST_WAYPOINTS_OF_CLOSED_LINE) {
            return false;
        }
        line.waypoints.remove(waypointIndex);
        return true;
    }
}

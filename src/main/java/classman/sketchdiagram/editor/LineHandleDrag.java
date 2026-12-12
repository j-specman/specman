package classman.sketchdiagram.editor;

import classman.common.editor.PointSnapper;
import classman.common.model.v001.PositionModel_V001;
import classman.sketchdiagram.model.v001.LineEndModel_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** The dragging of one point of a line: its start, a waypoint or its end, to a free place. The point follows the mouse by
 * the distance between where it was grabbed and its center, so it does not jump. It inclines to the coordinates of its
 * neighbors, so that horizontal and vertical lines are easy to get, else it lands on the grid. The start or the end of a
 * line with waypoints snaps onto the other end, which closes the line. The start and the end of a closed line are one
 * point, so they move together. */
final class LineHandleDrag extends SketchDrag {
    private final LineModel_V001 line;
    private final int index;
    private final int last;
    private final Point2D grabbed;
    private final Point2D pressedAt;
    private final GridSnap snap;
    private final double tolerance;
    private final List<Double> neighborXs = new ArrayList<>();
    private final List<Double> neighborYs = new ArrayList<>();
    private final boolean movesBothEnds;
    private final Point2D closeOnto;
    private final LineEndModel_V001 startBefore;
    private final LineEndModel_V001 endBefore;
    private final List<PositionModel_V001> waypointsBefore;
    private boolean moved;

    /** @param path the points of the line as it is drawn: start, waypoints, end
     * @param index the index of the dragged point in the path
     * @param tolerance how close, in units of the diagram, a coordinate has to come to one of a neighbor to incline to it,
     * and the point to the other end to close the line */
    LineHandleDrag(LineModel_V001 line, int index, List<Point2D.Double> path, Point2D pressedAt, GridSnap snap,
                   double tolerance) {
        this.line = line;
        this.index = index;
        this.last = path.size() - 1;
        this.grabbed = path.get(index);
        this.pressedAt = pressedAt;
        this.snap = snap;
        this.tolerance = tolerance;
        boolean isEnd = index == 0 || index == last;
        this.movesBothEnds = line.isClosed() && isEnd;
        this.closeOnto = closeOntoOf(line, index, last, path);
        this.startBefore = line.start;
        this.endBefore = line.end;
        this.waypointsBefore = new ArrayList<>(line.waypoints);
        collectNeighbors(path);
    }

    /** @return the other end if the dragged point is an end of a line with waypoints whose other end is a free point,
     * which the dragged end can snap onto to close the line, else null */
    private static Point2D closeOntoOf(LineModel_V001 line, int index, int last, List<Point2D.Double> path) {
        boolean canClose = !line.isClosed() && line.waypoints.size() >= LineWaypoints.LEAST_WAYPOINTS_OF_CLOSED_LINE;
        if (!canClose || (index != 0 && index != last)) {
            return null;
        }
        LineEndModel_V001 other = index == 0 ? line.end : line.start;
        return other.isGlued() ? null : path.get(index == 0 ? last : 0);
    }

    private void collectNeighbors(List<Point2D.Double> path) {
        if (movesBothEnds) {
            addNeighbor(path.get(1));
            addNeighbor(path.get(last - 1));
            return;
        }
        if (index > 0) {
            addNeighbor(path.get(index - 1));
        }
        if (index < last) {
            addNeighbor(path.get(index + 1));
        }
    }

    private void addNeighbor(Point2D neighbor) {
        neighborXs.add(neighbor.getX());
        neighborYs.add(neighbor.getY());
    }

    @Override
    boolean hasMoved() {
        return moved;
    }

    @Override
    void to(Point2D at) {
        Point2D raw = new Point2D.Double(grabbed.getX() + at.getX() - pressedAt.getX(),
            grabbed.getY() + at.getY() - pressedAt.getY());
        Point2D target = targetFor(raw);
        int x = (int) Math.round(target.getX());
        int y = (int) Math.round(target.getY());
        place(x, y);
        moved = x != Math.round(grabbed.getX()) || y != Math.round(grabbed.getY());
    }

    private Point2D targetFor(Point2D raw) {
        if (closeOnto != null && closeOnto.distance(raw) <= tolerance) {
            return closeOnto;
        }
        Point2D inclined = PointSnapper.snapped(raw, neighborXs, neighborYs, tolerance);
        double x = inclined.getX() != raw.getX() ? inclined.getX() : snap.snap(raw.getX());
        double y = inclined.getY() != raw.getY() ? inclined.getY() : snap.snap(raw.getY());
        return new Point2D.Double(x, y);
    }

    private void place(int x, int y) {
        if (index == 0 || index == last) {
            LineEndModel_V001 point = LineEndModel_V001.free(x, y);
            if (index == 0 || movesBothEnds) {
                line.start = point;
            }
            if (index == last || movesBothEnds) {
                line.end = point;
            }
        }
        else {
            line.waypoints.set(index - 1, new PositionModel_V001(x, y));
        }
    }

    @Override
    void cancel() {
        line.start = startBefore;
        line.end = endBefore;
        line.waypoints.clear();
        line.waypoints.addAll(waypointsBefore);
        moved = false;
    }
}

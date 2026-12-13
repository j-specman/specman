package classman.sketchdiagram.editor;

import classman.common.model.v001.PositionModel_V001;
import classman.sketchdiagram.model.v001.LineEndModel_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The dragging of a size handle of a closed line. The edges of the rectangle around the line which the handle stands on
 * follow the mouse, on the grid, the opposite edges stay, and all points of the line are scaled in proportion. The handles
 * stand {@link #OUTSET} outside the rectangle, so they never lie on a corner of the line. The line doesn't get smaller than
 * {@link #MINIMUM_SIZE} in a direction in which it has an extent. */
final class LineResizeDrag extends SketchDrag {
    static final int OUTSET = 8;
    static final int MINIMUM_SIZE = 10;

    private final LineModel_V001 line;
    private final ShapeHandle handle;
    private final GridSnap snap;
    private final Rectangle2D bounds;
    private final LineEndModel_V001 cornerBefore;
    private final List<PositionModel_V001> waypointsBefore;

    /** @param bounds the rectangle around the line as it is drawn */
    LineResizeDrag(LineModel_V001 line, ShapeHandle handle, Rectangle2D bounds, GridSnap snap) {
        this.line = line;
        this.handle = handle;
        this.snap = snap;
        this.bounds = bounds;
        this.cornerBefore = line.start;
        this.waypointsBefore = new ArrayList<>(line.waypoints);
    }

    @Override
    boolean hasMoved() {
        for (int i = 0; i < waypointsBefore.size(); i++) {
            PositionModel_V001 before = waypointsBefore.get(i);
            PositionModel_V001 now = line.waypoints.get(i);
            if (before.x != now.x || before.y != now.y) {
                return true;
            }
        }
        return !line.start.isSameAs(cornerBefore);
    }

    @Override
    void to(Point2D at) {
        to(at, false);
    }

    /** A corner handle with Shift keeps the proportions of the line: the mouse decides how many times larger it gets, the
     * width or the height, whichever the mouse asks more of, is on the grid. */
    @Override
    void to(Point2D at, boolean keepsProportions) {
        Rectangle2D free = freeRectangleFor(at);
        boolean hasProportions = bounds.getWidth() > 0 && bounds.getHeight() > 0;
        scaleTo(keepsProportions && handle.isCorner() && hasProportions ? proportional(free) : free);
    }

    private Rectangle2D proportional(Rectangle2D free) {
        double scale = Math.max(free.getWidth() / bounds.getWidth(), free.getHeight() / bounds.getHeight());
        double width = bounds.getWidth() * scale;
        double height = bounds.getHeight() * scale;
        double left = handle.movesWest ? bounds.getMaxX() - width : bounds.getMinX();
        double top = handle.movesNorth ? bounds.getMaxY() - height : bounds.getMinY();
        return new Rectangle2D.Double(left, top, width, height);
    }

    private Rectangle2D freeRectangleFor(Point2D at) {
        double left = bounds.getMinX();
        double top = bounds.getMinY();
        double right = bounds.getMaxX();
        double bottom = bounds.getMaxY();
        boolean hasWidth = bounds.getWidth() > 0;
        boolean hasHeight = bounds.getHeight() > 0;
        if (handle.movesWest && hasWidth) {
            left = Math.min(snap.snap(at.getX() + OUTSET), right - MINIMUM_SIZE);
        }
        else if (handle.movesEast && hasWidth) {
            right = Math.max(snap.snap(at.getX() - OUTSET), left + MINIMUM_SIZE);
        }
        if (handle.movesNorth && hasHeight) {
            top = Math.min(snap.snap(at.getY() + OUTSET), bottom - MINIMUM_SIZE);
        }
        else if (handle.movesSouth && hasHeight) {
            bottom = Math.max(snap.snap(at.getY() - OUTSET), top + MINIMUM_SIZE);
        }
        return new Rectangle2D.Double(left, top, right - left, bottom - top);
    }

    private void scaleTo(Rectangle2D scaled) {
        LineEndModel_V001 corner = LineEndModel_V001.free(scaledX(cornerBefore.x, scaled), scaledY(cornerBefore.y, scaled));
        line.start = corner;
        line.end = corner;
        for (int i = 0; i < waypointsBefore.size(); i++) {
            PositionModel_V001 before = waypointsBefore.get(i);
            line.waypoints.set(i, new PositionModel_V001(scaledX(before.x, scaled), scaledY(before.y, scaled)));
        }
    }

    private int scaledX(int x, Rectangle2D scaled) {
        return (int) Math.round(scaled.getMinX() + factor(scaled.getWidth(), bounds.getWidth()) * (x - bounds.getMinX()));
    }

    private int scaledY(int y, Rectangle2D scaled) {
        return (int) Math.round(scaled.getMinY() + factor(scaled.getHeight(), bounds.getHeight()) * (y - bounds.getMinY()));
    }

    /** @return how much longer the line gets, 1 for a line which has no extent in the direction, which can't be scaled */
    private static double factor(double scaledLength, double length) {
        return length == 0 ? 1 : scaledLength / length;
    }

    @Override
    void cancel() {
        line.start = cornerBefore;
        line.end = cornerBefore;
        line.waypoints.clear();
        line.waypoints.addAll(waypointsBefore);
    }
}

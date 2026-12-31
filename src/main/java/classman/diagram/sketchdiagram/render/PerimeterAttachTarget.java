package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.shape.ShapePaths;
import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.PathGeometry;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** A shape as the target of a line which is glued to it: the line ends at the border, either where it crosses it on its
 * way to the middle of the shape, or at a percent of the circumference. The border is a closed path, so the same class
 * serves boxes, ellipses and closed lines. */
public class PerimeterAttachTarget extends AttachTarget {
    private final List<Point2D.Double> border;
    private final Rectangle2D.Double bounds;

    /** @param border the closed path of the border, see {@link ShapePaths} */
    public PerimeterAttachTarget(List<Point2D.Double> border) {
        this.border = border;
        this.bounds = boundsOf(border);
    }

    private static Rectangle2D.Double boundsOf(List<Point2D.Double> path) {
        Rectangle2D.Double bounds = new Rectangle2D.Double(path.get(0).x, path.get(0).y, 0, 0);
        for (Point2D.Double point : path) {
            bounds.add(point);
        }
        return bounds;
    }

    /** The point where the border is crossed by the line from the given point to the middle of the shape: the one
     * farthest from the middle, if the line crosses it more than once. The middle if there is no crossing. */
    @Override
    public Point2D.Double endFacing(Point2D.Double from) {
        Point2D.Double center = center();
        double dx = from.x - center.x;
        double dy = from.y - center.y;
        double farthest = 0;
        for (int i = 0; i < border.size() - 1; i++) {
            double crossing = crossing(center, dx, dy, border.get(i), border.get(i + 1));
            farthest = Math.max(farthest, crossing);
        }
        return new Point2D.Double(center.x + dx * farthest, center.y + dy * farthest);
    }

    /** At which multiple of the vector (dx, dy) the ray from the origin crosses the part of the border from one point
     * to the next, 0 if it doesn't. */
    private double crossing(Point2D.Double origin, double dx, double dy, Point2D.Double from, Point2D.Double to) {
        double sx = to.x - from.x;
        double sy = to.y - from.y;
        double denominator = dx * sy - dy * sx;
        if (denominator == 0) {
            return 0;
        }
        double alongRay = ((from.x - origin.x) * sy - (from.y - origin.y) * sx) / denominator;
        double alongPart = ((from.x - origin.x) * dy - (from.y - origin.y) * dx) / denominator;
        return alongRay > 0 && alongPart >= 0 && alongPart <= 1 ? alongRay : 0;
    }

    @Override
    public Point2D.Double center() {
        return new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
    }

    @Override
    public Rectangle2D.Double box() {
        return bounds;
    }

    /** @return the point which lies the given percent of the circumference from the middle of the top side, clockwise */
    @Override
    public Point2D.Double pointAlong(double percent) {
        return PathGeometry.pointAlong(border, percent);
    }
}

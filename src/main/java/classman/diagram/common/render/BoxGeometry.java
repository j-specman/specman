package classman.diagram.common.render;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Points on and around the rectangle of a box. */
public final class BoxGeometry {
    private static final double INTERIOR_EPSILON = 1e-6;

    private BoxGeometry() {
    }

    public static Point2D.Double center(Rectangle2D box) {
        return new Point2D.Double(box.getCenterX(), box.getCenterY());
    }

    /** The point where the line from the center of the box to the target leaves the box. */
    public static Point2D.Double exitPoint(Rectangle2D box, Point2D target) {
        Point2D.Double center = center(box);
        double dx = target.getX() - center.x;
        double dy = target.getY() - center.y;
        if (dx == 0 && dy == 0) {
            return center;
        }
        double toVerticalSide = dx == 0 ? Double.POSITIVE_INFINITY : box.getWidth() / 2 / Math.abs(dx);
        double toHorizontalSide = dy == 0 ? Double.POSITIVE_INFINITY : box.getHeight() / 2 / Math.abs(dy);
        double scale = Math.min(toVerticalSide, toHorizontalSide);
        return new Point2D.Double(center.x + dx * scale, center.y + dy * scale);
    }

    /**
     * Where a line from a point outside of the box to a point on its border first enters the interior of the box, if
     * it runs through the box before it gets to the end. The line only touching the border at its end, running along
     * the border, or starting inside of the box doesn't count: null then.
     */
    public static Point2D.Double entryIntoInterior(Rectangle2D box, Point2D from, Point2D to) {
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double[] directions = {-dx, dx, -dy, dy};
        double[] distances = {from.getX() - box.getMinX(), box.getMaxX() - from.getX(),
            from.getY() - box.getMinY(), box.getMaxY() - from.getY()};
        double enter = 0;
        double exit = 1;
        for (int i = 0; i < directions.length; i++) {
            if (directions[i] == 0) {
                if (distances[i] < 0) {
                    return null;
                }
                continue;
            }
            double t = distances[i] / directions[i];
            if (directions[i] < 0) {
                enter = Math.max(enter, t);
            } else {
                exit = Math.min(exit, t);
            }
        }
        if (enter <= INTERIOR_EPSILON || exit - enter <= INTERIOR_EPSILON) {
            return null;
        }
        double middle = (enter + exit) / 2;
        double middleX = from.getX() + dx * middle;
        double middleY = from.getY() + dy * middle;
        boolean middleIsInside = middleX > box.getMinX() + INTERIOR_EPSILON && middleX < box.getMaxX() - INTERIOR_EPSILON
            && middleY > box.getMinY() + INTERIOR_EPSILON && middleY < box.getMaxY() - INTERIOR_EPSILON;
        return middleIsInside ? new Point2D.Double(from.getX() + dx * enter, from.getY() + dy * enter) : null;
    }

    /** The smallest rectangle which covers both. Either may be null, then the result is the other one. */
    public static Rectangle2D.Double union(Rectangle2D.Double first, Rectangle2D.Double second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        Rectangle2D.Double result = new Rectangle2D.Double();
        Rectangle2D.union(first, second, result);
        return result;
    }

    /** @return the offset limited to 0 up to the length */
    public static double clamp(double offset, double sideLength) {
        return Math.max(0, Math.min(offset, sideLength));
    }
}

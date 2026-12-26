package classman.diagram.common.render;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.Side_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Points on the sides of a box, where the ends of the lines of a diagram are anchored. */
public final class AnchorGeometry {
    private static final double FULL_PERCENT = 100.0;

    private AnchorGeometry() {
    }

    /** The point on a side of the box, the offset counted from the start of the side and limited to the side. */
    public static Point2D.Double sidePoint(Rectangle2D box, Side_V001 side, double offset) {
        switch (side) {
            case TOP:
                return new Point2D.Double(box.getX() + BoxGeometry.clamp(offset, box.getWidth()), box.getY());
            case BOTTOM:
                return new Point2D.Double(box.getX() + BoxGeometry.clamp(offset, box.getWidth()), box.getMaxY());
            case LEFT:
                return new Point2D.Double(box.getX(), box.getY() + BoxGeometry.clamp(offset, box.getHeight()));
            default:
                return new Point2D.Double(box.getMaxX(), box.getY() + BoxGeometry.clamp(offset, box.getHeight()));
        }
    }

    /** The point of the border of the box which the anchor names: its offset in pixels or in percent of the side. */
    public static Point2D.Double sidePoint(Rectangle2D box, AnchorModel_V001 anchor) {
        return anchor.percent ? sidePointPercent(box, anchor.side, anchor.offset)
            : sidePoint(box, anchor.side, anchor.offset);
    }

    /** The point on a side of the box, given in percent of the length of that side, counted from the start of the side. */
    public static Point2D.Double sidePointPercent(Rectangle2D box, Side_V001 side, double percent) {
        boolean horizontal = side == Side_V001.TOP || side == Side_V001.BOTTOM;
        double length = horizontal ? box.getWidth() : box.getHeight();
        return sidePoint(box, side, length * percent / FULL_PERCENT);
    }

    /** The anchor on the side of the box which is closest to the point, at the point of that side which is closest to
     * it, the offset in whole pixels. */
    public static AnchorModel_V001 nearestAnchor(String boxId, Rectangle2D box, Point2D point) {
        AnchorModel_V001 closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Side_V001 side : Side_V001.values()) {
            int offset = offsetOn(side, box, point);
            double distance = sidePoint(box, side, offset).distance(point);
            if (distance < closestDistance) {
                closest = new AnchorModel_V001(boxId, side, offset);
                closestDistance = distance;
            }
        }
        return closest;
    }

    /** The anchor on the side of the box which is closest to the point, like {@link #nearestAnchor}, but the offset is
     * given in whole percent of the length of the side, so the point moves with the side when the box is resized. */
    public static AnchorModel_V001 nearestAnchorInPercent(String boxId, Rectangle2D box, Point2D point) {
        AnchorModel_V001 closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Side_V001 side : Side_V001.values()) {
            AnchorModel_V001 anchor = AnchorModel_V001.onSidePercent(boxId, side, percentOn(side, box, point));
            double distance = sidePoint(box, anchor).distance(point);
            if (distance < closestDistance) {
                closest = anchor;
                closestDistance = distance;
            }
        }
        return closest;
    }

    /** How far from the start of the side the point is, in whole percent of the length of the side, between 0 and 100.
     * Only the coordinate along the side counts. */
    private static int percentOn(Side_V001 side, Rectangle2D box, Point2D point) {
        boolean horizontal = side == Side_V001.TOP || side == Side_V001.BOTTOM;
        double length = horizontal ? box.getWidth() : box.getHeight();
        if (length <= 0) {
            return 0;
        }
        return (int) Math.round(offsetOn(side, box, point) * FULL_PERCENT / length);
    }

    /** How far from the start of the side the point is, in whole pixels, at most the length of the side. Only the
     * coordinate along the side counts. */
    public static int offsetOn(Side_V001 side, Rectangle2D box, Point2D point) {
        boolean horizontal = side == Side_V001.TOP || side == Side_V001.BOTTOM;
        double along = horizontal ? point.getX() - box.getMinX() : point.getY() - box.getMinY();
        double length = horizontal ? box.getWidth() : box.getHeight();
        return (int) Math.round(BoxGeometry.clamp(along, length));
    }
}

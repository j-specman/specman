package classman.sequencediagram.render;

import classman.common.model.v001.Side_V001;
import classman.common.render.AnchorGeometry;
import classman.common.render.AttachTarget;
import classman.common.render.BoxGeometry;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * A lifeline as the target of an anchor line. A line which comes from a point not below the bottom of the head ends on
 * the head, any other ends on the dashed line of the lifeline at the height of that point, but not below its end. So
 * the place of the note decides, not where the user dropped the end of the line. An anchor fixes the end at a point of
 * the head or of the dashed line instead.
 */
class LifelineAttachTarget extends AttachTarget {
    private final LifelineArea area;

    LifelineAttachTarget(LifelineArea area) {
        this.area = area;
    }

    @Override
    public Point2D.Double endFacing(Point2D.Double from) {
        Rectangle2D.Double head = area.head;
        if (from.y <= head.getMaxY()) {
            return BoxGeometry.exitPoint(head, from);
        }
        return new Point2D.Double(area.centerX(), Math.min(from.y, area.lineBottom));
    }

    @Override
    public Point2D.Double center() {
        return BoxGeometry.center(area.head);
    }

    /** A point of the border of the head. */
    @Override
    public Point2D.Double anchorPoint(Side_V001 side, double offset) {
        return AnchorGeometry.sidePoint(area.head, side, offset);
    }

    /** A point of the dashed line below the head, the percent counted from the bottom of the head to the end of the line. */
    @Override
    public Point2D.Double pointAlong(double percent) {
        double top = area.head.getMaxY();
        return new Point2D.Double(area.centerX(), top + (area.lineBottom - top) * percent / 100);
    }
}

package classman.sequencediagram.render;

import classman.common.render.AttachTarget;
import classman.common.render.BoxGeometry;

import java.awt.geom.Point2D;

/** A message as the target of an anchor line: the line ends on its arrow at the x of the point it comes from, kept
 * between the two ends of the arrow. */
class MessageAttachTarget extends AttachTarget {
    private final MessageArea area;

    MessageAttachTarget(MessageArea area) {
        this.area = area;
    }

    @Override
    public Point2D.Double endFacing(Point2D.Double from) {
        double left = Math.min(area.fromX, area.toX);
        return new Point2D.Double(left + BoxGeometry.clamp(from.x - left, Math.abs(area.toX - area.fromX)),
            area.arrowY);
    }

    @Override
    public Point2D.Double center() {
        return new Point2D.Double((area.fromX + area.toX) / 2, area.arrowY);
    }
}

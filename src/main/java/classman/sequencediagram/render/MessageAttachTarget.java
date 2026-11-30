package classman.sequencediagram.render;

import classman.common.model.v001.AnchorModel_V001;
import classman.common.render.AttachTarget;
import classman.common.render.BoxGeometry;
import classman.common.render.PathGeometry;

import java.awt.geom.Point2D;
import java.util.List;

/** A message as the target of an anchor line: the line ends on its arrow at the x of the point it comes from, kept
 * between the two ends of the arrow, or at the point which an anchor gives. */
public class MessageAttachTarget extends AttachTarget {
    private final MessageArea area;

    public MessageAttachTarget(MessageArea area) {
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

    /** The y which a waypoint needs for the line to the arrow to run horizontally. */
    @Override
    public Double alignmentY() {
        return area.arrowY;
    }

    /** The point of the arrow which is closest to the point. */
    @Override
    public AnchorModel_V001 anchorNear(String id, Point2D point) {
        List<Point2D.Double> arrow = List.of(new Point2D.Double(area.fromX, area.arrowY),
            new Point2D.Double(area.toX, area.arrowY));
        return AnchorModel_V001.onLine(id, (int) Math.round(PathGeometry.percentNear(arrow, point)));
    }

    /** A point of the arrow, the percent counted from its start. */
    @Override
    public Point2D.Double pointAlong(double percent) {
        return new Point2D.Double(area.fromX + (area.toX - area.fromX) * percent / 100, area.arrowY);
    }
}

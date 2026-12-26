package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.PathGeometry;

import java.awt.geom.Point2D;
import java.util.List;

/** A message as the target of an anchor line: the line ends on its arrow at the point which is closest to the point it
 * comes from, or at the point which an anchor gives. The arrow of a self message is its loop. */
public class MessageAttachTarget extends AttachTarget {
    private final MessageArea area;

    public MessageAttachTarget(MessageArea area) {
        this.area = area;
    }

    @Override
    public Point2D.Double endFacing(Point2D.Double from) {
        List<Point2D> arrow = area.path();
        return PathGeometry.pointAlong(arrow, PathGeometry.percentNear(arrow, from));
    }

    @Override
    public Point2D.Double center() {
        return PathGeometry.pointAlong(area.path(), 50);
    }

    /** The y which a waypoint needs for the line to the arrow to run horizontally. */
    @Override
    public Double alignmentY() {
        return area.arrowY;
    }

    /** The point of the arrow which is closest to the point. */
    @Override
    public AnchorModel_V001 anchorNear(String id, Point2D point) {
        return AnchorModel_V001.onLine(id, (int) Math.round(PathGeometry.percentNear(area.path(), point)));
    }

    /** A point of the arrow, the percent counted from its start. */
    @Override
    public Point2D.Double pointAlong(double percent) {
        return PathGeometry.pointAlong(area.path(), percent);
    }
}

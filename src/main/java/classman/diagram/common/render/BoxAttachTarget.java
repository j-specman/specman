package classman.diagram.common.render;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.model.v001.Side_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** A box as the target of an attached line, like a class or a fragment: the line ends at the border of the box, on the
 * way to its middle. */
public class BoxAttachTarget extends AttachTarget {
    private final Rectangle2D.Double area;

    public BoxAttachTarget(Rectangle2D.Double area) {
        this.area = area;
    }

    @Override
    public Point2D.Double endFacing(Point2D.Double from) {
        return BoxGeometry.exitPoint(area, from);
    }

    @Override
    public Point2D.Double center() {
        return BoxGeometry.center(area);
    }

    @Override
    public Rectangle2D.Double box() {
        return area;
    }

    @Override
    public Double alignmentX() {
        return area.getCenterX();
    }

    @Override
    public Double alignmentY() {
        return area.getCenterY();
    }

    @Override
    public Point2D.Double anchorPoint(Side_V001 side, double offset) {
        return AnchorGeometry.sidePoint(area, side, offset);
    }

    @Override
    public Point2D.Double anchorPointPercent(Side_V001 side, double percent) {
        return AnchorGeometry.sidePointPercent(area, side, percent);
    }

    @Override
    public AnchorModel_V001 anchorNear(String id, Point2D point) {
        return AnchorGeometry.nearestAnchor(id, area, point);
    }
}

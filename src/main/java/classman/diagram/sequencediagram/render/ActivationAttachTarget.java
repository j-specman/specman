package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.common.render.AnchorGeometry;
import classman.diagram.common.render.BoxAttachTarget;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The bar of an activation as the target of an attached line. Unlike a box, a point on its border is fixed in percent
 * of the side, so it keeps its place relative to the bar when the bar gets longer or shorter. */
public class ActivationAttachTarget extends BoxAttachTarget {
    private final Rectangle2D.Double bar;

    public ActivationAttachTarget(Rectangle2D.Double bar) {
        super(bar);
        this.bar = bar;
    }

    @Override
    public AnchorModel_V001 anchorNear(String id, Point2D point) {
        return AnchorGeometry.nearestAnchorInPercent(id, bar, point);
    }
}

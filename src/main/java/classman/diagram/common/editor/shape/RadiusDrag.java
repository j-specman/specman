package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.BoxModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The dragging of the radius handle of a box, which stands on the top edge where the rounding of the top left corner
 * begins. The radius is how far right of the corner the mouse is, in whole units, between 0 and half of the shorter
 * side. */
public final class RadiusDrag implements ShapeDrag {
    private final BoxModel_V001 box;
    private final int radiusBefore;
    private final int largestRadius;
    private final double left;

    /** @param frame the box as it is drawn */
    public RadiusDrag(BoxModel_V001 box, Rectangle2D frame) {
        this.box = box;
        this.left = frame.getMinX();
        this.radiusBefore = box.radius;
        this.largestRadius = (int) Math.floor(Math.min(frame.getWidth(), frame.getHeight()) / 2);
    }

    @Override
    public boolean hasMoved() {
        return box.radius != radiusBefore;
    }

    @Override
    public void to(Point2D at, boolean keepsProportions) {
        int wanted = (int) Math.round(at.getX() - left);
        box.radius = Math.max(0, Math.min(wanted, largestRadius));
    }

    @Override
    public void cancel() {
        box.radius = radiusBefore;
    }
}

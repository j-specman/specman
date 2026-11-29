package classman.sequencediagram.render;

import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Where a lifeline is: the box of its head, its stereotype, and the dashed line below it down to its end. */
public class LifelineArea {
    public final LifelineModel_V001 lifeline;
    public final Rectangle2D.Double head;
    /** The row of the stereotype with its angle brackets, null if the head has no stereotype row. */
    public final Rectangle2D.Double stereotypeRow;
    /** The area of the stereotype text between the angle brackets, null if the head has no stereotype row. */
    public final Rectangle2D.Double stereotypeText;
    /** The y of the lower end of the dashed line. */
    public final double lineBottom;

    public LifelineArea(LifelineModel_V001 lifeline, Rectangle2D.Double head, Rectangle2D.Double stereotypeRow,
                        Rectangle2D.Double stereotypeText, double lineBottom) {
        this.lifeline = lifeline;
        this.head = head;
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
        this.lineBottom = lineBottom;
    }

    /** The x of the middle of the lifeline, which is what at(x) tells. */
    public double centerX() {
        return head.getCenterX();
    }

    /** @return true if the point is in the head, or at most the tolerance away from the line below it */
    public boolean contains(Point2D point, double tolerance) {
        boolean isOnLine = Math.abs(point.getX() - centerX()) <= tolerance
            && point.getY() >= head.getMaxY() && point.getY() <= lineBottom;
        return head.contains(point) || isOnLine;
    }
}

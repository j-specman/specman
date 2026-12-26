package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Where a lifeline is: the box of its head, its stereotype, and the dashed line below it down to its end. */
public class LifelineArea {
    /** The least space between the heads of two lifelines. */
    public static final double MIN_HEAD_DISTANCE = SequenceDiagramStyle.MIN_HEAD_DISTANCE;
    /** What the head shows in front of the type. */
    public static final String TYPE_PREFIX = ": ";
    public final LifelineModel_V001 lifeline;
    public final Rectangle2D.Double head;
    /** The row of the stereotype with its angle brackets, null if the head has no stereotype row. */
    public final Rectangle2D.Double stereotypeRow;
    /** The area of the stereotype text between the angle brackets, null if the head has no stereotype row. */
    public final Rectangle2D.Double stereotypeText;
    /** The area of the name, where the user types it: as wide as its widest line, at the middle of the head where the name
     * is empty. */
    public final Rectangle2D.Double nameText;
    /** The area of the type behind its colon, null if the head has no type row. */
    public final Rectangle2D.Double typeText;
    /** The rows of the tagged values which the user can change, in the order they are shown. */
    public final Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows;
    /** The y of the lower end of the dashed line. */
    public final double lineBottom;
    /** The dashed line as it is in the scene, so that it can be found there and drawn thicker. */
    public final SceneLine line;

    public LifelineArea(LifelineModel_V001 lifeline, Rectangle2D.Double head, Rectangle2D.Double stereotypeRow,
                        Rectangle2D.Double stereotypeText, Rectangle2D.Double nameText, Rectangle2D.Double typeText,
                        Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows,
                        double lineBottom, SceneLine line) {
        this.lifeline = lifeline;
        this.head = head;
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
        this.nameText = nameText;
        this.typeText = typeText;
        this.taggedValueRows = Collections.unmodifiableMap(new LinkedHashMap<>(taggedValueRows));
        this.lineBottom = lineBottom;
        this.line = line;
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

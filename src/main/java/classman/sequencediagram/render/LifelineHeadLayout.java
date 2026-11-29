package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.BoxLayout;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out head of a lifeline: the box with its parts, and where its stereotype is. */
final class LifelineHeadLayout extends BoxLayout {
    /** The row of the stereotype with its angle brackets, relative to the top left corner of the head, null if the
     * head has no stereotype row. */
    final Rectangle2D.Double stereotypeRow;
    /** The text between the angle brackets, relative to the top left corner of the head, null if there is no row. */
    final Rectangle2D.Double stereotypeText;

    LifelineHeadLayout(double width, double height, List<AbstractSceneElement> elements, double outset,
                       Rectangle2D.Double stereotypeRow, Rectangle2D.Double stereotypeText) {
        super(width, height, elements, outset);
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
    }

    /** @return the row of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeRowAt(double x, double y) {
        return movedBy(stereotypeRow, x, y);
    }

    /** @return the text of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeTextAt(double x, double y) {
        return movedBy(stereotypeText, x, y);
    }

    private static Rectangle2D.Double movedBy(Rectangle2D.Double area, double x, double y) {
        if (area == null) {
            return null;
        }
        return new Rectangle2D.Double(area.x + x, area.y + y, area.width, area.height);
    }
}

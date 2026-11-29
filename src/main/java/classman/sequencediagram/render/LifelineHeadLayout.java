package classman.sequencediagram.render;

import classman.common.model.v001.TaggedValueModel_V001;
import classman.common.render.AbstractSceneElement;
import classman.common.render.BoxLayout;

import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A laid out head of a lifeline: the box with its parts, and where its stereotype and tagged values are. */
final class LifelineHeadLayout extends BoxLayout {
    /** The row of the stereotype with its angle brackets, relative to the top left corner of the head, null if the
     * head has no stereotype row. */
    final Rectangle2D.Double stereotypeRow;
    /** The text between the angle brackets, relative to the top left corner of the head, null if there is no row. */
    final Rectangle2D.Double stereotypeText;
    /** The rows of the tagged values which the user can change, relative to the top left corner of the head. */
    final Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows;

    LifelineHeadLayout(double width, double height, List<AbstractSceneElement> elements, double outset,
                       Rectangle2D.Double stereotypeRow, Rectangle2D.Double stereotypeText,
                       Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows) {
        super(width, height, elements, outset);
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
        this.taggedValueRows = taggedValueRows;
    }

    /** @return the row of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeRowAt(double x, double y) {
        return movedBy(stereotypeRow, x, y);
    }

    /** @return the text of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeTextAt(double x, double y) {
        return movedBy(stereotypeText, x, y);
    }

    /** @return the rows of the tagged values with the head at the given point */
    Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRowsAt(double x, double y) {
        Map<TaggedValueModel_V001, Rectangle2D.Double> moved = new LinkedHashMap<>();
        taggedValueRows.forEach((tag, row) -> moved.put(tag, movedBy(row, x, y)));
        return moved;
    }

    private static Rectangle2D.Double movedBy(Rectangle2D.Double area, double x, double y) {
        if (area == null) {
            return null;
        }
        return new Rectangle2D.Double(area.x + x, area.y + y, area.width, area.height);
    }
}

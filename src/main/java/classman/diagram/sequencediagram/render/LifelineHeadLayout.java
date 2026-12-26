package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxLayout;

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
    /** The area of the name, relative to the top left corner of the head: as wide as its widest line, as high as its lines,
     * and at the middle of the name where the name is empty. */
    final Rectangle2D.Double nameText;
    /** The text of the type behind its colon, relative to the top left corner of the head, null if there is no type row. */
    final Rectangle2D.Double typeText;
    /** The rows of the tagged values which the user can change, relative to the top left corner of the head. */
    final Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows;
    /** The y, relative to the top of the head, where the arrow which constructs the lifeline ends. */
    final double constructionY;
    /** How far from the middle of the lifeline that arrow ends: at the side of the box, at the arms of an actor. */
    final double constructionReach;

    LifelineHeadLayout(double width, double height, List<AbstractSceneElement> elements, double outset,
                       Rectangle2D.Double stereotypeRow, Rectangle2D.Double stereotypeText, Rectangle2D.Double nameText,
                       Rectangle2D.Double typeText,
                       Map<TaggedValueModel_V001, Rectangle2D.Double> taggedValueRows, double constructionY,
                       double constructionReach) {
        super(width, height, elements, outset);
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
        this.nameText = nameText;
        this.typeText = typeText;
        this.taggedValueRows = taggedValueRows;
        this.constructionY = constructionY;
        this.constructionReach = constructionReach;
    }

    /** @return the row of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeRowAt(double x, double y) {
        return movedBy(stereotypeRow, x, y);
    }

    /** @return the text of the stereotype with the head at the given point, null if there is none */
    Rectangle2D.Double stereotypeTextAt(double x, double y) {
        return movedBy(stereotypeText, x, y);
    }

    /** @return the area of the name with the head at the given point */
    Rectangle2D.Double nameTextAt(double x, double y) {
        return movedBy(nameText, x, y);
    }

    /** @return the text of the type with the head at the given point, null if there is none */
    Rectangle2D.Double typeTextAt(double x, double y) {
        return movedBy(typeText, x, y);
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

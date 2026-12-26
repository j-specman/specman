package classman.diagram.sketchdiagram.editor;

import java.awt.geom.Rectangle2D;

/** The six ways to align elements with each other, as in PowerPoint: with the edge or the middle of the frame around
 * all of them. */
enum SketchAlign {
    LEFT, CENTER, RIGHT, TOP, MIDDLE, BOTTOM;

    /** @return how far an element with the frame is moved horizontally to be aligned in the frame of all */
    double shiftX(Rectangle2D element, Rectangle2D all) {
        return switch (this) {
            case LEFT -> all.getMinX() - element.getMinX();
            case CENTER -> all.getCenterX() - element.getCenterX();
            case RIGHT -> all.getMaxX() - element.getMaxX();
            default -> 0;
        };
    }

    /** @return how far an element with the frame is moved vertically to be aligned in the frame of all */
    double shiftY(Rectangle2D element, Rectangle2D all) {
        return switch (this) {
            case TOP -> all.getMinY() - element.getMinY();
            case MIDDLE -> all.getCenterY() - element.getCenterY();
            case BOTTOM -> all.getMaxY() - element.getMaxY();
            default -> 0;
        };
    }
}

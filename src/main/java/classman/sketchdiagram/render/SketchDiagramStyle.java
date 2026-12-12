package classman.sketchdiagram.render;

import classman.common.render.DiagramStyle;

/** The measures and colors which only sketch diagrams have, next to those of {@link DiagramStyle}. */
public final class SketchDiagramStyle {
    /** The background of a box and an ellipse which have none of their own: paper white, so shapes cover what lies below. */
    public static final String SHAPE_FILL = DiagramStyle.WHITE;
    /** The space between the text of a text field and its border. */
    public static final double TEXT_FIELD_PADDING = 2;
    /** The space between the text of an ellipse and the border of the rectangle which fits into the ellipse. */
    public static final double ELLIPSE_TEXT_PADDING = 2;
    /** The share of its width and height of an ellipse which the rectangle for its text has: the largest one which fits. */
    public static final double ELLIPSE_TEXT_SHARE = Math.sqrt(0.5);
    /** Into how many parts the circumference of an ellipse is cut, to find points on it. */
    public static final int ELLIPSE_STEPS = 96;
    /** Into how many parts the circumference of a rounded corner is cut, to find points on it. */
    public static final int CORNER_STEPS = 8;

    private SketchDiagramStyle() {
    }
}

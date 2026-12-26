package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.DiagramStyle;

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
    /** How much of its colors a removed icon keeps. */
    public static final double REMOVED_ICON_OPACITY = 0.4;
    /** The color of the stroke through a removed icon: black with the opacity of the faded icon, so that it has the grey
     * of a faded black icon on white and a darker grey where it crosses the motif. */
    public static final String REMOVED_ICON_STRIKE_COLOR =
        String.format("#000000%02x", Math.round(REMOVED_ICON_OPACITY * 255));
    /** The width of the stroke through a removed icon as a share of the shorter side of the icon, so that it is fine on
     * a small icon and thicker on a large one. */
    public static final double REMOVED_ICON_STRIKE_SHARE = 0.06;
    /** Into how many parts the circumference of a rounded corner is cut, to find points on it. */
    public static final int CORNER_STEPS = 8;

    private SketchDiagramStyle() {
    }
}

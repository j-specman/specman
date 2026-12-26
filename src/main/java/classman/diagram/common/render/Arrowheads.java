package classman.diagram.common.render;

import java.awt.geom.Point2D;

import static classman.diagram.common.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.diagram.common.render.DiagramStyle.ARROW_LENGTH;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;

/** The arrowheads which lines of all diagram kinds end in: open, and filled. */
public final class Arrowheads {

    private Arrowheads() {
    }

    /** @param direction the unit vector from the tip back into the line */
    public static ScenePolyline open(Point2D.Double tip, double[] direction, String stroke) {
        return open(tip, direction, stroke, 1);
    }

    /** @param direction the unit vector from the tip back into the line
     * @param scale the factor for the length and the width of the standard arrowhead */
    public static ScenePolyline open(Point2D.Double tip, double[] direction, String stroke, double scale) {
        double[] base = along(tip, direction, ARROW_LENGTH * scale);
        double sideX = -direction[1] * ARROW_HALF_WIDTH * scale;
        double sideY = direction[0] * ARROW_HALF_WIDTH * scale;
        return new ScenePolyline(
            new double[]{base[0] - sideX, tip.x, base[0] + sideX},
            new double[]{base[1] - sideY, tip.y, base[1] + sideY}, false, stroke, STROKE_WIDTH);
    }

    /** @param direction the unit vector from the tip back into the line
     * @return a filled triangle of the size of the open arrowhead, in the one color */
    public static ScenePolygon filled(Point2D.Double tip, double[] direction, String color) {
        return filled(tip, direction, color, 1);
    }

    /** @param direction the unit vector from the tip back into the line
     * @param scale the factor for the length and the width of the standard arrowhead
     * @return a filled triangle of the size of the open arrowhead, in the one color */
    public static ScenePolygon filled(Point2D.Double tip, double[] direction, String color, double scale) {
        return triangle(tip, direction, color, color, scale);
    }

    /** @param direction the unit vector from the tip back into the line
     * @return a triangle of the size of the open arrowhead, with a white inside and the stroke around it */
    public static ScenePolygon hollow(Point2D.Double tip, double[] direction, String stroke) {
        return hollow(tip, direction, stroke, 1);
    }

    /** @param direction the unit vector from the tip back into the line
     * @param scale the factor for the length and the width of the standard arrowhead
     * @return a triangle of the size of the open arrowhead, with a white inside and the stroke around it */
    public static ScenePolygon hollow(Point2D.Double tip, double[] direction, String stroke, double scale) {
        return triangle(tip, direction, DiagramStyle.WHITE, stroke, scale);
    }

    private static ScenePolygon triangle(Point2D.Double tip, double[] direction, String fill, String stroke,
                                         double scale) {
        double[] base = along(tip, direction, ARROW_LENGTH * scale);
        double sideX = -direction[1] * ARROW_HALF_WIDTH * scale;
        double sideY = direction[0] * ARROW_HALF_WIDTH * scale;
        return new ScenePolygon(
            new double[]{tip.x, base[0] - sideX, base[0] + sideX},
            new double[]{tip.y, base[1] - sideY, base[1] + sideY}, fill, stroke);
    }

    /** @return the point which is the distance away from the start in the direction, a unit vector */
    public static double[] along(Point2D.Double start, double[] direction, double distance) {
        return new double[]{start.x + direction[0] * distance, start.y + direction[1] * distance};
    }
}

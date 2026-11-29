package classman.classdiagram.render;

import java.awt.geom.Point2D;

import static classman.classdiagram.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.classdiagram.render.DiagramStyle.ARROW_LENGTH;
import static classman.classdiagram.render.DiagramStyle.STROKE_WIDTH;

/** The open arrowhead which lines of all diagram forms end in. */
public final class Arrowheads {

    private Arrowheads() {
    }

    /** @param direction the unit vector from the tip back into the line */
    public static ScenePolyline open(Point2D.Double tip, double[] direction, String stroke) {
        double[] base = along(tip, direction, ARROW_LENGTH);
        double sideX = -direction[1] * ARROW_HALF_WIDTH;
        double sideY = direction[0] * ARROW_HALF_WIDTH;
        return new ScenePolyline(
            new double[]{base[0] - sideX, tip.x, base[0] + sideX},
            new double[]{base[1] - sideY, tip.y, base[1] + sideY}, false, stroke, STROKE_WIDTH);
    }

    /** @return the point which is the distance away from the start in the direction, a unit vector */
    public static double[] along(Point2D.Double start, double[] direction, double distance) {
        return new double[]{start.x + direction[0] * distance, start.y + direction[1] * distance};
    }
}

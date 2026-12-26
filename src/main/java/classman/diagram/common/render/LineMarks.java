package classman.diagram.common.render;

import java.awt.geom.Point2D;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.CROSS_HALF_SIZE;
import static classman.diagram.common.render.DiagramStyle.RELATION_HIGHLIGHT_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STRIKE_COLOR;
import static classman.diagram.common.render.DiagramStyle.STRIKE_WIDTH;

/** The marks which all lines of a diagram get when a change set added or removed them. */
public final class LineMarks {

    private LineMarks() {
    }

    /** The thick line in the color of the change set which goes below the line. */
    public static ScenePolyline thickLine(List<Point2D.Double> path, String color) {
        double[] xs = new double[path.size()];
        double[] ys = new double[path.size()];
        for (int i = 0; i < path.size(); i++) {
            xs[i] = path.get(i).x;
            ys[i] = path.get(i).y;
        }
        return new ScenePolyline(xs, ys, false, color, RELATION_HIGHLIGHT_WIDTH).keepingVisible();
    }

    /** The cross on a removed line. */
    public static List<SceneLine> cross(Point2D.Double center) {
        return List.of(
            new SceneLine(center.x - CROSS_HALF_SIZE, center.y - CROSS_HALF_SIZE,
                center.x + CROSS_HALF_SIZE, center.y + CROSS_HALF_SIZE, false, STRIKE_COLOR, 2 * STRIKE_WIDTH),
            new SceneLine(center.x - CROSS_HALF_SIZE, center.y + CROSS_HALF_SIZE,
                center.x + CROSS_HALF_SIZE, center.y - CROSS_HALF_SIZE, false, STRIKE_COLOR, 2 * STRIKE_WIDTH));
    }
}

package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.SceneLine;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;

/** Where a destroy is: the middle of its X on the lifeline which ends there, and the row of the time it takes. */
public class DestroyArea {
    public final DestroyModel_V001 destroy;
    /** The x of the middle of the X, the x of the lifeline. */
    public final double x;
    /** The y of the middle of the X, and the row of the time which the destroy takes. */
    public final double y;
    /** The two lines of the X as they are in the scene, so that they can be found there and drawn thicker. */
    public final List<SceneLine> cross;

    public DestroyArea(DestroyModel_V001 destroy, double x, double y, List<SceneLine> cross) {
        this.destroy = destroy;
        this.x = x;
        this.y = y;
        this.cross = List.copyOf(cross);
    }

    /** @return the square which the X takes up */
    public Rectangle2D frame() {
        return new Rectangle2D.Double(x - END_CROSS_HALF, y - END_CROSS_HALF, 2 * END_CROSS_HALF, 2 * END_CROSS_HALF);
    }

    /** @return true if the point is at most the tolerance away from the middle of the X */
    public boolean contains(Point2D point, double tolerance) {
        return Math.abs(point.getX() - x) <= tolerance + END_CROSS_HALF
            && Math.abs(point.getY() - y) <= tolerance + END_CROSS_HALF;
    }
}

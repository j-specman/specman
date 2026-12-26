package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.render.SceneConnectionLine;
import classman.diagram.common.render.ScenePolyline;

import java.awt.geom.Point2D;
import java.util.List;

/** Where an anchor line is: the dashed line from its note to its target, for whoever has to find it with the mouse. */
public class AnchorLineArea extends SceneConnectionLine {
    public final AnchorLineModel_V001 anchorLine;

    AnchorLineArea(AnchorLineModel_V001 anchorLine, ScenePolyline line) {
        super(line, List.of());
        this.anchorLine = anchorLine;
    }

    @Override
    public AnchorLineArea withStrokeWidth(double width) {
        return new AnchorLineArea(anchorLine, line.withStrokeWidth(width).withRoundCorners());
    }

    /** @return true if the point is at most the tolerance away from the line */
    public boolean contains(Point2D point, double tolerance) {
        return distanceTo(point) <= tolerance;
    }
}

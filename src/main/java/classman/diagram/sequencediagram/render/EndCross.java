package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.SceneLine;

import java.util.List;

import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;

/** The X which stands at the end of a lifeline which a delete destroys. */
final class EndCross {
    private EndCross() {
    }

    /** @return the two crossing lines of the X with its middle at the point */
    static List<SceneLine> at(double x, double y, String color) {
        return List.of(
            new SceneLine(x - END_CROSS_HALF, y - END_CROSS_HALF, x + END_CROSS_HALF, y + END_CROSS_HALF, false, color,
                STROKE_WIDTH),
            new SceneLine(x - END_CROSS_HALF, y + END_CROSS_HALF, x + END_CROSS_HALF, y - END_CROSS_HALF, false, color,
                STROKE_WIDTH));
    }
}

package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.ChangePalette;
import classman.common.render.LineMarks;
import classman.common.render.SceneLine;
import classman.sequencediagram.model.v001.DestroyModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.VEILED_LINE;

/** Lays out the X of a destroy. An added or removed destroy gets thick lines in the color of the change set under it,
 * a removed one is veiled. */
final class DestroyLayouter {
    private final ChangePalette palette;

    DestroyLayouter(ChangePalette palette) {
        this.palette = palette;
    }

    /** @return the X of the destroy with its marks, whose middle is at the point. The lines of the X are the ones
     * which the editor can draw thicker. */
    List<AbstractSceneElement> layout(DestroyModel_V001 destroy, double x, double y,
                                      List<SceneLine> crossOut) {
        List<SceneLine> cross = EndCross.at(x, y, destroy.isRemoved() ? VEILED_LINE : STROKE);
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (destroy.change != null) {
            for (SceneLine line : cross) {
                elements.add(LineMarks.thickLine(
                    List.of(new Point2D.Double(line.x1, line.y1), new Point2D.Double(line.x2, line.y2)),
                    palette.strong(destroy.change.changeSet)));
            }
        }
        elements.addAll(cross);
        crossOut.addAll(cross);
        return elements;
    }
}

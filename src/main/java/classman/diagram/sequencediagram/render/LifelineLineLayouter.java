package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LineMarks;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.StyleColors;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.VEILED_LINE;

/** Lays out the dashed line below the head of a lifeline, in the line color of its style. An added or removed lifeline
 * has a thick colored line under it. */
final class LifelineLineLayouter {
    private final ChangePalette palette;

    LifelineLineLayouter(ChangePalette palette) {
        this.palette = palette;
    }

    /** @return the dashed line, which {@link #layout} puts into the scene and the area of the lifeline keeps */
    SceneLine dashedLine(LifelineModel_V001 lifeline, double center, double top, double bottom) {
        return new SceneLine(center, top, center, bottom, true,
            new StyleColors(null, lifeline.style.lineColor, null, null, STROKE, VEILED_LINE).line(lifeline.isRemoved()),
            STROKE_WIDTH);
    }

    List<AbstractSceneElement> layout(LifelineModel_V001 lifeline, SceneLine dashedLine) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (lifeline.change != null) {
            elements.add(LineMarks.thickLine(
                List.of(new Point2D.Double(dashedLine.x1, dashedLine.y1), new Point2D.Double(dashedLine.x2, dashedLine.y2)),
                palette.strong(lifeline.change.changeSet)));
        }
        elements.add(dashedLine);
        return elements;
    }
}

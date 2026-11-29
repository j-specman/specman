package classman.sequencediagram.render;

import classman.classdiagram.render.AbstractSceneElement;
import classman.classdiagram.render.ChangePalette;
import classman.classdiagram.render.LineMarks;
import classman.classdiagram.render.SceneLine;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.classdiagram.render.DiagramStyle.STROKE;
import static classman.classdiagram.render.DiagramStyle.STROKE_WIDTH;
import static classman.classdiagram.render.DiagramStyle.VEILED_LINE;

/** Lays out the dashed line below the head of a lifeline. An added or removed lifeline has a thick colored line under it. */
final class LifelineLineLayouter {
    private final ChangePalette palette;

    LifelineLineLayouter(ChangePalette palette) {
        this.palette = palette;
    }

    List<AbstractSceneElement> layout(LifelineModel_V001 lifeline, double center, double top, double bottom) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (lifeline.change != null) {
            elements.add(LineMarks.thickLine(
                List.of(new Point2D.Double(center, top), new Point2D.Double(center, bottom)),
                palette.strong(lifeline.change.changeSet)));
        }
        elements.add(new SceneLine(center, top, center, bottom, true, lifeline.isRemoved() ? VEILED_LINE : STROKE,
            STROKE_WIDTH));
        return elements;
    }
}

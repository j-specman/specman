package classman.sketchdiagram.render;

import classman.common.render.DiagramStyle;
import classman.common.render.LinePattern;
import classman.sketchdiagram.model.v001.OutlineModel_V001;

/** What the outline of a shape or a line from the model means for the scene. */
final class SketchOutlines {

    private SketchOutlines() {
    }

    static double widthOf(OutlineModel_V001 outline) {
        return outline.width == null ? DiagramStyle.STROKE_WIDTH : outline.width;
    }

    static LinePattern patternOf(OutlineModel_V001 outline) {
        return LinePattern.valueOf(outline.pattern.name());
    }
}

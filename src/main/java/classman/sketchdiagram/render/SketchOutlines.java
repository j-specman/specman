package classman.sketchdiagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.DiagramStyle;
import classman.common.render.LinePattern;
import classman.common.render.SketchyLook;
import classman.sketchdiagram.model.v001.OutlineModel_V001;

import java.util.List;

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

    /** @return the elements which are drawn for the outline: as they are, or looking drawn by hand if it is sketchy */
    static List<AbstractSceneElement> looked(OutlineModel_V001 outline, List<AbstractSceneElement> elements) {
        return outline.isSketchy ? SketchyLook.of(elements) : elements;
    }
}

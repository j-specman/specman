package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.LinePattern;
import classman.diagram.common.render.SketchyLook;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;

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

    /** @param id the ID of the element, which its hand-drawn look follows, null if it has none
     * @return the elements which are drawn for the outline: as they are, or looking drawn by hand if it is sketchy */
    static List<AbstractSceneElement> looked(String id, OutlineModel_V001 outline,
                                                List<AbstractSceneElement> elements) {
        return outline.isSketchy ? SketchyLook.of(elements, id) : elements;
    }
}

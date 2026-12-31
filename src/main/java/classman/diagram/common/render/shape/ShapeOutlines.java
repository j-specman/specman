package classman.diagram.common.render.shape;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.LinePattern;
import classman.diagram.common.render.SketchyLook;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;

import java.util.List;

/** What the outline of a shape or a line from the model means for the scene. */
public final class ShapeOutlines {

    private ShapeOutlines() {
    }

    public static double widthOf(OutlineModel_V001 outline) {
        return outline.width == null ? DiagramStyle.STROKE_WIDTH : outline.width;
    }

    public static LinePattern patternOf(OutlineModel_V001 outline) {
        return LinePattern.valueOf(outline.pattern.name());
    }

    /** @param id the ID of the element, which its hand-drawn look follows, null if it has none
     * @return the elements which are drawn for the outline: as they are, or looking drawn by hand if it is sketchy */
    public static List<AbstractSceneElement> looked(String id, OutlineModel_V001 outline,
                                                List<AbstractSceneElement> elements) {
        return outline.isSketchy ? SketchyLook.of(elements, id) : elements;
    }
}

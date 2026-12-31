package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeLook;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;

import java.util.EnumSet;
import java.util.Set;

/** What the format painter takes from a shape and gives to another shape or to a line: the look of the shape, see
 * {@link ShapeLook}. A line takes the style and the outline, but no text properties. */
final class SketchTextLook {
    private final ShapeLook look;

    SketchTextLook(AbstractShapeModel_V001 source) {
        this.look = new ShapeLook(source);
    }

    /** Gives the shape the look.
     * @return true if the shape looks different now */
    boolean applyTo(AbstractShapeModel_V001 target) {
        return look.applyTo(target);
    }

    /** Gives the line what it can show of the look: the parts of the style which both have (a closed line has a fill,
     * an open one has none) and, if the shape has an outline, its width, pattern and hand-drawn look. Arrowheads stay.
     * @return true if the line looks different now */
    boolean applyTo(LineModel_V001 target) {
        Set<StyleProperty_V001> common = EnumSet.noneOf(StyleProperty_V001.class);
        common.addAll(look.styleProperties());
        common.retainAll(LineFormatting.stylePropertiesOf(target));
        ElementStyleModel_V001 nextStyle = target.style.with(look.style(), common);
        boolean changed = !nextStyle.equals(target.style);
        target.style = nextStyle;
        OutlineModel_V001 outline = look.outline();
        if (outline != null) {
            changed |= !target.outline.isSameAs(outline);
            target.outline = outline;
        }
        return changed;
    }
}

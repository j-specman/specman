package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;

import java.util.EnumSet;
import java.util.Set;

/** What the format painter takes from a line and gives to another: the color of the line and, if the target is closed,
 * the fill, the arrowheads with their sizes, the width, the pattern and the hand-drawn look. A shape takes what it can
 * show of it: the parts of the style which both have, and the outline if it has one. */
final class SketchLineLook {
    private final ElementStyleModel_V001 style;
    private final Set<StyleProperty_V001> styleProperties;
    private final Arrowhead_V001 startArrowhead;
    private final Arrowhead_V001 endArrowhead;
    private final ArrowSize_V001 startArrowSize;
    private final ArrowSize_V001 endArrowSize;
    private final OutlineModel_V001 outline;

    SketchLineLook(LineModel_V001 source) {
        this.style = source.style.copy();
        this.styleProperties = LineFormatting.stylePropertiesOf(source);
        this.startArrowhead = source.startArrowhead;
        this.endArrowhead = source.endArrowhead;
        this.startArrowSize = source.startArrowSize;
        this.endArrowSize = source.endArrowSize;
        this.outline = source.outline.copy();
    }

    /** Gives the line the look.
     * @return true if the line looks different now */
    boolean applyTo(LineModel_V001 target) {
        ElementStyleModel_V001 nextStyle = target.style.with(style, LineFormatting.stylePropertiesOf(target));
        boolean changed = !nextStyle.equals(target.style) || target.startArrowhead != startArrowhead
            || target.endArrowhead != endArrowhead || target.startArrowSize != startArrowSize
            || target.endArrowSize != endArrowSize || !target.outline.isSameAs(outline);
        target.style = nextStyle;
        target.startArrowhead = startArrowhead;
        target.endArrowhead = endArrowhead;
        target.startArrowSize = startArrowSize;
        target.endArrowSize = endArrowSize;
        target.outline = outline.copy();
        return changed;
    }

    /** Gives the shape what it can show of the look. Its text, bold, italic and alignment stay.
     * @return true if the shape looks different now */
    boolean applyTo(AbstractShapeModel_V001 target) {
        Set<StyleProperty_V001> common = EnumSet.noneOf(StyleProperty_V001.class);
        common.addAll(styleProperties);
        common.retainAll(target.styleProperties());
        ElementStyleModel_V001 nextStyle = target.style.with(style, common);
        boolean changed = !nextStyle.equals(target.style);
        target.style = nextStyle;
        if (target instanceof AbstractOutlinedShapeModel_V001 outlined) {
            changed |= !outlined.outline.isSameAs(outline);
            outlined.outline = outline.copy();
        }
        return changed;
    }
}

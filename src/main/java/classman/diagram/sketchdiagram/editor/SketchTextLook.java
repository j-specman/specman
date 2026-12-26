package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.diagram.sketchdiagram.render.SketchShapeLayouter;

import java.util.EnumSet;
import java.util.Set;

/** What the format painter takes from a shape and gives to another: its style (as far as both have the same parts),
 * bold, italic, the alignment of its text and, between shapes which have an outline, its width and pattern. Size and
 * radius stay as they are. A line takes the style and the outline, but no text properties. */
final class SketchTextLook {
    private final ElementStyleModel_V001 style;
    private final Set<StyleProperty_V001> styleProperties;
    private final boolean bold;
    private final boolean italic;
    private final TextAlignModel_V001 align;
    private final OutlineModel_V001 outline;

    SketchTextLook(AbstractShapeModel_V001 source) {
        this.style = source.style.copy();
        this.styleProperties = EnumSet.noneOf(StyleProperty_V001.class);
        this.styleProperties.addAll(source.styleProperties());
        this.bold = source.bold;
        this.italic = source.italic;
        this.align = SketchShapeLayouter.alignOf(source);
        this.outline = source instanceof AbstractOutlinedShapeModel_V001 outlined ? outlined.outline.copy() : null;
    }

    /** Gives the shape the look.
     * @return true if the shape looks different now */
    boolean applyTo(AbstractShapeModel_V001 target) {
        Set<StyleProperty_V001> common = EnumSet.noneOf(StyleProperty_V001.class);
        common.addAll(styleProperties);
        common.retainAll(target.styleProperties());
        ElementStyleModel_V001 nextStyle = target.style.with(style, common);
        boolean changed = !nextStyle.equals(target.style) || target.bold != bold || target.italic != italic;
        target.style = nextStyle;
        target.bold = bold;
        target.italic = italic;
        changed |= takeOutline(target);
        return ShapeFormatting.assignAlign(target, align) || changed;
    }

    private boolean takeOutline(AbstractShapeModel_V001 target) {
        if (outline == null || !(target instanceof AbstractOutlinedShapeModel_V001 outlined)) {
            return false;
        }
        boolean changed = !outlined.outline.isSameAs(outline);
        outlined.outline = outline.copy();
        return changed;
    }

    /** Gives the line what it can show of the look: the parts of the style which both have (a closed line has a fill,
     * an open one has none) and, if the shape has an outline, its width, pattern and hand-drawn look. Arrowheads stay.
     * @return true if the line looks different now */
    boolean applyTo(LineModel_V001 target) {
        Set<StyleProperty_V001> common = EnumSet.noneOf(StyleProperty_V001.class);
        common.addAll(styleProperties);
        common.retainAll(LineFormatting.stylePropertiesOf(target));
        ElementStyleModel_V001 nextStyle = target.style.with(style, common);
        boolean changed = !nextStyle.equals(target.style);
        target.style = nextStyle;
        if (outline != null) {
            changed |= !target.outline.isSameAs(outline);
            target.outline = outline.copy();
        }
        return changed;
    }
}

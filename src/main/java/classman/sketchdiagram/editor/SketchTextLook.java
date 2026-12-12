package classman.sketchdiagram.editor;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.OutlineModel_V001;
import classman.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.sketchdiagram.render.SketchShapeLayouter;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** What the format painter takes from a shape and gives to another: its style (as far as both have the same parts),
 * bold, italic, the alignment of its text and, between shapes which have an outline, its width and pattern. Size and
 * radius stay as they are. */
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
        this.outline = source instanceof AbstractOutlinedShapeModel_V001 outlined ? copyOf(outlined.outline) : null;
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
        boolean changed = !Objects.equals(outlined.outline.width, outline.width) || outlined.outline.pattern != outline.pattern;
        outlined.outline = copyOf(outline);
        return changed;
    }

    private static OutlineModel_V001 copyOf(OutlineModel_V001 original) {
        OutlineModel_V001 copy = new OutlineModel_V001();
        copy.width = original.width;
        copy.pattern = original.pattern;
        return copy;
    }
}

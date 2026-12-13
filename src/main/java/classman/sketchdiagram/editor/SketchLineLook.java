package classman.sketchdiagram.editor;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.ArrowSize_V001;
import classman.sketchdiagram.model.v001.Arrowhead_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;
import classman.sketchdiagram.model.v001.LinePattern_V001;

import java.util.Objects;

/** What the format painter takes from a line and gives to another: the color of the line and, if the target is closed,
 * the fill, the arrowheads with their sizes, the width and the pattern. */
final class SketchLineLook {
    private final ElementStyleModel_V001 style;
    private final Arrowhead_V001 startArrowhead;
    private final Arrowhead_V001 endArrowhead;
    private final ArrowSize_V001 startArrowSize;
    private final ArrowSize_V001 endArrowSize;
    private final Integer width;
    private final LinePattern_V001 pattern;

    SketchLineLook(LineModel_V001 source) {
        this.style = source.style.copy();
        this.startArrowhead = source.startArrowhead;
        this.endArrowhead = source.endArrowhead;
        this.startArrowSize = source.startArrowSize;
        this.endArrowSize = source.endArrowSize;
        this.width = source.outline.width;
        this.pattern = source.outline.pattern;
    }

    /** Gives the line the look.
     * @return true if the line looks different now */
    boolean applyTo(LineModel_V001 target) {
        ElementStyleModel_V001 nextStyle = target.style.with(style, LineFormatting.stylePropertiesOf(target));
        boolean changed = !nextStyle.equals(target.style) || target.startArrowhead != startArrowhead
            || target.endArrowhead != endArrowhead || target.startArrowSize != startArrowSize
            || target.endArrowSize != endArrowSize || !Objects.equals(target.outline.width, width)
            || target.outline.pattern != pattern;
        target.style = nextStyle;
        target.startArrowhead = startArrowhead;
        target.endArrowhead = endArrowhead;
        target.startArrowSize = startArrowSize;
        target.endArrowSize = endArrowSize;
        target.outline.width = width;
        target.outline.pattern = pattern;
        return changed;
    }
}

package classman.sketchdiagram.editor;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.ArrowSize_V001;
import classman.sketchdiagram.model.v001.Arrowhead_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;
import classman.sketchdiagram.model.v001.OutlineModel_V001;

/** What the format painter takes from a line and gives to another: the color of the line and, if the target is closed,
 * the fill, the arrowheads with their sizes, the width, the pattern and the hand-drawn look. */
final class SketchLineLook {
    private final ElementStyleModel_V001 style;
    private final Arrowhead_V001 startArrowhead;
    private final Arrowhead_V001 endArrowhead;
    private final ArrowSize_V001 startArrowSize;
    private final ArrowSize_V001 endArrowSize;
    private final OutlineModel_V001 outline;

    SketchLineLook(LineModel_V001 source) {
        this.style = source.style.copy();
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
}

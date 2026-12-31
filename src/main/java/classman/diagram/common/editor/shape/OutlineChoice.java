package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;

import java.util.Objects;

/** What the user chose for the width, the pattern and the hand-drawn look of an outline in a style dialog: null, or
 * false for the width, means the user has not touched the control, so outlines which differ keep what they have. A
 * width of null, once chosen, is the standard width. */
public final class OutlineChoice {
    public boolean isWidthChosen;
    public Integer width;
    public LinePattern_V001 pattern;
    public Boolean isSketchy;

    /** @return the outline the preview shows: the one of the template, with what the user chose */
    public OutlineModel_V001 appliedTo(OutlineModel_V001 template) {
        OutlineModel_V001 outline = template.copy();
        applyTo(outline);
        return outline;
    }

    /** Gives the outline what the user chose.
     * @return true if the outline looks different now */
    public boolean applyTo(OutlineModel_V001 outline) {
        boolean changed = false;
        if (isWidthChosen && !Objects.equals(outline.width, width)) {
            outline.width = width;
            changed = true;
        }
        if (pattern != null && outline.pattern != pattern) {
            outline.pattern = pattern;
            changed = true;
        }
        if (isSketchy != null && outline.isSketchy != isSketchy) {
            outline.isSketchy = isSketchy;
            changed = true;
        }
        return changed;
    }
}

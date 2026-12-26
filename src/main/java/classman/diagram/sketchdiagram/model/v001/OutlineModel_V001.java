package classman.diagram.sketchdiagram.model.v001;

import java.util.Objects;

/** The line of a line element, or the outline of a box or an ellipse, beyond its color: how wide it is and how it is
 * drawn. The standard outline is one pixel wide, solid and clean. */
public class OutlineModel_V001 {
    /** The width in pixels, null for the standard width. */
    public Integer width;
    public LinePattern_V001 pattern = LinePattern_V001.SOLID;
    /** True if the outline is drawn as by hand, a little crooked. */
    public boolean isSketchy;

    /** @return true if the line has the standard look */
    public boolean isStandard() {
        return width == null && pattern == LinePattern_V001.SOLID && !isSketchy;
    }

    public OutlineModel_V001 copy() {
        OutlineModel_V001 copy = new OutlineModel_V001();
        copy.width = width;
        copy.pattern = pattern;
        copy.isSketchy = isSketchy;
        return copy;
    }

    public boolean isSameAs(OutlineModel_V001 other) {
        return Objects.equals(width, other.width) && pattern == other.pattern && isSketchy == other.isSketchy;
    }
}

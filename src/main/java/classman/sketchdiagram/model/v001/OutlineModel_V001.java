package classman.sketchdiagram.model.v001;

/** The line of a line element, or the outline of a box or an ellipse, beyond its color: how wide it is and how it is
 * drawn. The standard outline is one pixel wide and solid. */
public class OutlineModel_V001 {
    /** The width in pixels, null for the standard width. */
    public Integer width;
    public LinePattern_V001 pattern = LinePattern_V001.SOLID;

    /** @return true if the line has the standard look */
    public boolean isStandard() {
        return width == null && pattern == LinePattern_V001.SOLID;
    }
}

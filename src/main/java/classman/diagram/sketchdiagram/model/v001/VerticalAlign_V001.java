package classman.diagram.sketchdiagram.model.v001;

import java.util.Locale;

/** Where the text of a box, ellipse or text field stands between its top and bottom edge. It only matters if the
 * element is higher than its text. */
public enum VerticalAlign_V001 {
    TOP,
    MIDDLE,
    BOTTOM;

    /** @return the word of the source, like middle */
    public String keyword() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static VerticalAlign_V001 fromKeyword(String keyword) {
        return valueOf(keyword.toUpperCase(Locale.ROOT));
    }
}

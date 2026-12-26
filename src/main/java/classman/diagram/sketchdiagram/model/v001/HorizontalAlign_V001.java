package classman.diagram.sketchdiagram.model.v001;

import java.util.Locale;

/** Where the text of a box, ellipse or text field stands between its left and right edge. */
public enum HorizontalAlign_V001 {
    LEFT,
    CENTER,
    RIGHT;

    /** @return the word of the source, like center */
    public String keyword() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static HorizontalAlign_V001 fromKeyword(String keyword) {
        return valueOf(keyword.toUpperCase(Locale.ROOT));
    }
}

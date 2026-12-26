package classman.diagram.sketchdiagram.model.v001;

import java.util.Locale;

/** How large the arrowhead at an end of a line is, as a multiple of the standard arrowhead: half, one, one and a half. */
public enum ArrowSize_V001 {
    SMALL(0.5),
    MEDIUM(1),
    LARGE(1.5);

    /** The factor for the length and the width of the standard arrowhead. */
    public final double scale;

    ArrowSize_V001(double scale) {
        this.scale = scale;
    }

    /** @return the word of the source, like small */
    public String keyword() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the size which the word of the source names, like large */
    public static ArrowSize_V001 fromKeyword(String keyword) {
        return valueOf(keyword.toUpperCase(Locale.ROOT));
    }
}

package classman.diagram.sketchdiagram.model.v001;

import java.util.Locale;

/** What is drawn at an end of a line: nothing, an open arrowhead (two strokes), a filled triangle or a hollow one. */
public enum Arrowhead_V001 {
    NONE,
    OPEN,
    FILLED,
    HOLLOW;

    /** @return the word of the source, like filled */
    public String keyword() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the arrowhead which the word of the source names, like hollow */
    public static Arrowhead_V001 fromKeyword(String keyword) {
        return valueOf(keyword.toUpperCase(Locale.ROOT));
    }
}

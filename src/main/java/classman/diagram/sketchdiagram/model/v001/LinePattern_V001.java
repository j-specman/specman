package classman.diagram.sketchdiagram.model.v001;

import java.util.Locale;

/** How a line or an outline is drawn. */
public enum LinePattern_V001 {
    SOLID,
    DASHED,
    DOTTED;

    /** @return the word of the source, like dashed */
    public String keyword() {
        return name().toLowerCase(Locale.ROOT);
    }
}

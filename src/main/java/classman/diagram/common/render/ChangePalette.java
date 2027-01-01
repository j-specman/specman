package classman.diagram.common.render;

import static classman.diagram.common.render.DiagramStyle.PALE_SHARE;
import static classman.diagram.common.render.DiagramStyle.UNKNOWN_CHANGE_COLOR;
import static classman.diagram.common.render.DiagramStyle.WHITE;

/** The colors of the change marks: the strong color of a change set, its pale variant, and the color of the small dots. */
public class ChangePalette {
    private final ChangeColors colors;

    public ChangePalette(ChangeColors colors) {
        this.colors = colors;
    }

    public String strong(String changeSet) {
        String color = colors.strongColorOf(changeSet);
        return color == null ? UNKNOWN_CHANGE_COLOR : color;
    }

    /** @return the color of a small dot which tells the change set: stronger than the marks, as the dot is so small */
    public String dot(String changeSet) {
        String color = colors.dotColorOf(changeSet);
        return color == null ? UNKNOWN_CHANGE_COLOR : color;
    }

    public String pale(String changeSet) {
        return ColorMix.blend(strong(changeSet), WHITE, PALE_SHARE);
    }
}

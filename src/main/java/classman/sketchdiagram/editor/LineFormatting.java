package classman.sketchdiagram.editor;

import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.StyleProperty_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The look of the selected lines: what they have in common, which the style dialog shows, and changing it for all of
 * them. Each change tells whether it changed anything. */
final class LineFormatting {
    private final List<LineModel_V001> lines;

    LineFormatting(List<LineModel_V001> lines) {
        this.lines = lines;
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    LineModel_V001 first() {
        return lines.get(0);
    }

    /** @return the parts of the style the dialog offers: the color of the line, and the fill if a line is closed */
    Set<StyleProperty_V001> styleProperties() {
        return propertiesFor(lines.stream().anyMatch(LineModel_V001::isClosed));
    }

    /** Gives each line what the user chose in the style dialog: the parts of the style which it can show (an open line
     * has no fill), the arrowheads and the outline, where the user touched them. */
    boolean apply(SketchLineChoice choice) {
        boolean changed = false;
        for (LineModel_V001 line : lines) {
            ElementStyleModel_V001 next = line.style.with(choice.style, stylePropertiesOf(line));
            changed |= !next.equals(line.style);
            line.style = next;
            changed |= choice.look.outline.applyTo(line.outline);
            if (choice.look.startArrowhead != null) {
                changed |= line.startArrowhead != choice.look.startArrowhead;
                line.startArrowhead = choice.look.startArrowhead;
            }
            if (choice.look.endArrowhead != null) {
                changed |= line.endArrowhead != choice.look.endArrowhead;
                line.endArrowhead = choice.look.endArrowhead;
            }
        }
        return changed;
    }

    /** @return the parts of the style which show on the line: an open line has no fill */
    static Set<StyleProperty_V001> stylePropertiesOf(LineModel_V001 line) {
        return propertiesFor(line.isClosed());
    }

    private static Set<StyleProperty_V001> propertiesFor(boolean isClosed) {
        return isClosed
            ? EnumSet.of(StyleProperty_V001.FILL, StyleProperty_V001.LINE_COLOR)
            : EnumSet.of(StyleProperty_V001.LINE_COLOR);
    }
}

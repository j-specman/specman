package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;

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
            changed |= applyArrowheads(line, choice.look);
        }
        return changed;
    }

    /** Gives the line the kinds and sizes of arrowheads which the user touched; a size only stays with an arrowhead.
     * @return true if the line has other arrowheads now */
    private static boolean applyArrowheads(LineModel_V001 line, LineLookChoice look) {
        Arrowhead_V001 startKind = line.startArrowhead;
        Arrowhead_V001 endKind = line.endArrowhead;
        ArrowSize_V001 startSize = line.startArrowSize;
        ArrowSize_V001 endSize = line.endArrowSize;
        if (look.startArrowhead != null) {
            line.startArrowhead = look.startArrowhead;
        }
        if (look.endArrowhead != null) {
            line.endArrowhead = look.endArrowhead;
        }
        if (look.startArrowSize != null) {
            line.startArrowSize = look.startArrowSize;
        }
        if (look.endArrowSize != null) {
            line.endArrowSize = look.endArrowSize;
        }
        line.normalizeArrowSizes();
        return line.startArrowhead != startKind || line.endArrowhead != endKind
            || line.startArrowSize != startSize || line.endArrowSize != endSize;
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

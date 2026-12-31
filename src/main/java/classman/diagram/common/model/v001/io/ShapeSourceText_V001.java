package classman.diagram.common.model.v001.io;

import classman.diagram.common.model.v001.shape.AbstractOutlinedShapeModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWidth;
import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.model.v001.shared.io.SourceText_V001.appendStyle;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.model.v001.shared.io.SourceText_V001.quoted;

/** How the shapes of {@code common.model.v001.shape} are written in the source of every diagram form which has them. */
public final class ShapeSourceText_V001 {

    private ShapeSourceText_V001() {
    }

    /** Writes one line: the keyword, the ID and the change mark, the place and the size, what belongs to the kind, the
     * look of the text, the style, the outline and the text. */
    public static void appendShape(StringBuilder out, String keyword, AbstractShapeModel_V001 shape, String indent) {
        out.append(indent).append(keyword);
        appendId(out, shape.id);
        appendChange(out, shape.change);
        out.append(" at(").append(shape.x).append(", ").append(shape.y).append(')');
        if (shape.height != null) {
            out.append(" size(").append(shape.width).append(", ").append(shape.height).append(')');
        }
        else {
            appendWidth(out, shape.width);
        }
        if (shape instanceof BoxModel_V001 box && box.radius > 0) {
            out.append(" radius=").append(box.radius);
        }
        if (shape.align != null) {
            out.append(" align(").append(shape.align.horizontal.keyword()).append(", ")
                .append(shape.align.vertical.keyword()).append(')');
        }
        if (shape.bold) {
            out.append(" bold");
        }
        if (shape.italic) {
            out.append(" italic");
        }
        appendStyle(out, shape.style);
        if (shape instanceof AbstractOutlinedShapeModel_V001 outlined) {
            appendOutline(out, outlined.outline);
        }
        if (shape.text != null || shape.textChange != null) {
            out.append(' ').append(quoted(shape.text == null ? "" : shape.text));
            appendTextChange(out, shape.textChange);
        }
        out.append('\n');
    }

    /** Writes the line(...) of an outline or of a line element, nothing for the standard look. */
    public static void appendOutline(StringBuilder out, OutlineModel_V001 outline) {
        if (outline.isStandard()) {
            return;
        }
        List<String> entries = new ArrayList<>();
        if (outline.width != null) {
            entries.add("width=" + outline.width);
        }
        if (outline.pattern != LinePattern_V001.SOLID) {
            entries.add(outline.pattern.keyword());
        }
        if (outline.isSketchy) {
            entries.add("sketchy");
        }
        out.append(" line(").append(String.join(", ", entries)).append(')');
    }
}

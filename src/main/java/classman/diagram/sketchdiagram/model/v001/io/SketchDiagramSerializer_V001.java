package classman.diagram.sketchdiagram.model.v001.io;

import classman.model.v001.shared.io.EnvelopeLine_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.BoxModel_V001;
import classman.diagram.sketchdiagram.model.v001.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.LinePattern_V001;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Lexer;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendSettings;
import static classman.model.v001.shared.io.SourceText_V001.appendStyle;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWaypoints;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWidth;
import static classman.model.v001.shared.io.SourceText_V001.isPlainName;
import static classman.model.v001.shared.io.SourceText_V001.quoted;

/** Writes a sketch diagram model as text in the canonical form: reading it again gives the same model. */
public class SketchDiagramSerializer_V001 {
    private static final String INDENT = "    ";
    private static final String ENVELOPE = EnvelopeLine_V001.of(SketchDiagramModel_V001.class);

    private final Set<String> keywords = new HashSet<>();

    public SketchDiagramSerializer_V001() {
        for (int type = 1; type <= SketchDiagram_V001Lexer.VOCABULARY.getMaxTokenType(); type++) {
            String literal = SketchDiagram_V001Lexer.VOCABULARY.getLiteralName(type);
            if (literal != null && literal.matches("'[a-z]+'")) {
                keywords.add(literal.substring(1, literal.length() - 1));
            }
        }
    }

    public String serialize(SketchDiagramModel_V001 model) {
        StringBuilder out = new StringBuilder(ENVELOPE).append('\n');
        out.append(SketchDiagramModel_V001.KEYWORD);
        if (model.name != null) {
            out.append(' ').append(name(model.name));
            appendTextChange(out, model.nameChange);
        }
        appendId(out, model.id);
        out.append(" {\n");
        appendSettings(out, model.settings, INDENT);
        for (AbstractElementModel_V001 element : model.elements) {
            appendElement(out, element, INDENT);
        }
        return out.append("}\n").toString();
    }

    private void appendElement(StringBuilder out, AbstractElementModel_V001 element, String indent) {
        if (element instanceof BoxModel_V001 box) {
            appendShape(out, "box", box, indent);
        } else if (element instanceof EllipseModel_V001 ellipse) {
            appendShape(out, "ellipse", ellipse, indent);
        } else if (element instanceof TextFieldModel_V001 textField) {
            appendShape(out, "text", textField, indent);
        } else if (element instanceof IconModel_V001 icon) {
            appendIcon(out, icon, indent);
        } else if (element instanceof LineModel_V001 line) {
            appendLine(out, line, indent);
        } else if (element instanceof GroupModel_V001 group) {
            appendGroup(out, group, indent);
        } else {
            throw new IllegalArgumentException("Unknown diagram element: " + element.getClass().getName());
        }
    }

    /** One line: the keyword, the ID and the change mark, the place and the size, what belongs to the kind, the look of
     * the text, the style, the outline and the text. */
    private void appendShape(StringBuilder out, String keyword, AbstractShapeModel_V001 shape, String indent) {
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

    private void appendIcon(StringBuilder out, IconModel_V001 icon, String indent) {
        out.append(indent).append("icon");
        appendId(out, icon.id);
        appendChange(out, icon.change);
        out.append(" at(").append(icon.x).append(", ").append(icon.y).append(") size(").append(icon.width).append(", ")
            .append(icon.height).append(") ");
        if (icon.opacity != IconModel_V001.FULL_OPACITY) {
            out.append("opacity=").append(icon.opacity).append(' ');
        }
        out.append(quoted(icon.iconName));
        appendId(out, icon.stereotypeId);
        out.append('\n');
    }

    private void appendLine(StringBuilder out, LineModel_V001 line, String indent) {
        out.append(indent).append("line");
        appendId(out, line.id);
        appendChange(out, line.change);
        out.append(" from ");
        appendEnd(out, line.start);
        if (!line.waypoints.isEmpty()) {
            out.append(" via");
            appendWaypoints(out, line.waypoints);
        }
        out.append(" to ");
        appendEnd(out, line.end);
        appendArrows(out, line);
        appendStyle(out, line.style);
        appendOutline(out, line.outline);
        out.append('\n');
    }

    private void appendEnd(StringBuilder out, LineEndModel_V001 end) {
        if (!end.isGlued()) {
            out.append('(').append(end.x).append(", ").append(end.y).append(')');
            return;
        }
        out.append(end.shapeId);
        if (end.percent != null) {
            out.append('@').append(end.percent).append('%');
        }
    }

    private void appendArrows(StringBuilder out, LineModel_V001 line) {
        List<String> ends = new ArrayList<>();
        if (line.startArrowhead != Arrowhead_V001.NONE) {
            ends.add(arrowEntry("start", line.startArrowhead, line.startArrowSize));
        }
        if (line.endArrowhead != Arrowhead_V001.NONE) {
            ends.add(arrowEntry("end", line.endArrowhead, line.endArrowSize));
        }
        if (!ends.isEmpty()) {
            out.append(" arrows(").append(String.join(", ", ends)).append(')');
        }
    }

    /** @return the end alone for a standard open arrowhead, else with the kind, like end=filled, and the size if it is not
     * the standard one, like end=filled small */
    private String arrowEntry(String end, Arrowhead_V001 arrowhead, ArrowSize_V001 size) {
        String entry = arrowhead == Arrowhead_V001.OPEN ? end : end + "=" + arrowhead.keyword();
        return size == ArrowSize_V001.MEDIUM ? entry : entry + " " + size.keyword();
    }

    private void appendOutline(StringBuilder out, OutlineModel_V001 outline) {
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

    private void appendGroup(StringBuilder out, GroupModel_V001 group, String indent) {
        out.append(indent).append("group");
        appendId(out, group.id);
        appendChange(out, group.change);
        out.append(" {\n");
        for (AbstractElementModel_V001 member : group.members) {
            appendElement(out, member, indent + INDENT);
        }
        out.append(indent).append("}\n");
    }

    /** A diagram name: quoted if it has special characters or is a keyword. */
    private String name(String name) {
        return isPlainName(name) && !keywords.contains(name) ? name : quoted(name);
    }
}

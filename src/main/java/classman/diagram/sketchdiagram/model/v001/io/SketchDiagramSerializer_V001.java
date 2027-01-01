package classman.diagram.sketchdiagram.model.v001.io;

import classman.model.v001.shared.io.EnvelopeLine_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.io.ShapeSourceText_V001;
import classman.diagram.common.model.v001.io.LinkSourceText_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.common.model.v001.shape.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagram_V001Lexer;
import classman.diagram.common.model.v001.shape.TextFieldModel_V001;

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
            ShapeSourceText_V001.appendShape(out, "box", box, indent);
        } else if (element instanceof EllipseModel_V001 ellipse) {
            ShapeSourceText_V001.appendShape(out, "ellipse", ellipse, indent);
        } else if (element instanceof TextFieldModel_V001 textField) {
            ShapeSourceText_V001.appendShape(out, "text", textField, indent);
        } else if (element instanceof IconModel_V001 icon) {
            appendIcon(out, icon, indent);
        } else if (element instanceof LinkModel_V001 link) {
            LinkSourceText_V001.appendLink(out, link, indent);
        } else if (element instanceof LineModel_V001 line) {
            appendLine(out, line, indent);
        } else if (element instanceof GroupModel_V001 group) {
            appendGroup(out, group, indent);
        } else {
            throw new IllegalArgumentException("Unknown diagram element: " + element.getClass().getName());
        }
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
        ShapeSourceText_V001.appendOutline(out, line.outline);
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

package classman.diagram.classdiagram.model.v001.io;

import classman.model.v001.shared.io.EnvelopeLine_V001;
import classman.model.v001.shared.io.SourceText_V001;
import classman.model.v001.shared.io.ClassMemberWriter_V001;
import classman.model.v001.shared.io.SourceText_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.io.ShapeSourceText_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.io.LinkSourceText_V001;
import classman.diagram.classdiagram.model.v001.AssocClassLinkModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.AnchorModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagram_V001Lexer;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.CompartmentVisibility_V001;
import classman.model.v001.shared.MethodModel_V001;
import classman.model.v001.shared.Multiplicity_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.classdiagram.model.v001.RouteModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;
import classman.diagram.common.model.v001.TextPlaceModel_V001;

import java.util.List;

import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.anchorText;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendAttachRoute;
import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendSettings;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendLabelPlace;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendPosition;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWidth;
import static classman.model.v001.shared.io.SourceText_V001.appendStereotype;
import static classman.model.v001.shared.io.SourceText_V001.appendStyle;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWaypoints;
import static classman.model.v001.shared.io.SourceText_V001.quoted;

/** Writes a class diagram model as text in the canonical form: reading it again gives the same model. */
public class ClassDiagramSerializer_V001 {
    private static final String INDENT = "    ";
    private static final String ENVELOPE = EnvelopeLine_V001.of(ClassDiagramModel_V001.class);

    private final ClassMemberWriter_V001 members = new ClassMemberWriter_V001(ClassDiagram_V001Lexer::new);

    public String serialize(ClassDiagramModel_V001 model) {
        StringBuilder out = new StringBuilder(ENVELOPE).append('\n');
        out.append(ClassDiagramModel_V001.KEYWORD);
        if (model.name != null) {
            out.append(' ').append(members.name(model.name));
            appendTextChange(out, model.nameChange);
        }
        appendId(out, model.id);
        out.append(" {\n");
        appendSettings(out, model.settings, INDENT);
        boolean first = true;
        for (AbstractDiagramElementModel_V001 element : model.elements) {
            if (!first) {
                out.append('\n');
            }
            first = false;
            appendElement(out, element);
        }
        return out.append("}\n").toString();
    }

    private void appendElement(StringBuilder out, AbstractDiagramElementModel_V001 element) {
        if (element instanceof ClassModel_V001 classModel) {
            appendClass(out, INDENT, classModel.kind.keyword, classModel);
        } else if (element instanceof AbstractRelationModel_V001 relation) {
            appendRelation(out, relation);
        } else if (element instanceof NoteModel_V001 note) {
            appendNote(out, note);
        } else if (element instanceof AnchorLineModel_V001 line) {
            appendAttachLine(out, "anchor", line);
        } else if (element instanceof BoxModel_V001 box) {
            ShapeSourceText_V001.appendShape(out, "box", box, INDENT);
        } else if (element instanceof LinkModel_V001 link) {
            LinkSourceText_V001.appendLink(out, link, INDENT);
        } else if (element instanceof AssocClassLinkModel_V001 link) {
            appendAttachLine(out, SourceText_V001.ASSOC_CLASS_WORD, link);
        } else {
            throw new IllegalArgumentException("Unknown diagram element: " + element.getClass().getName());
        }
    }

    // ---- classes ----

    private void appendClass(StringBuilder out, String indent, String keyword, ClassModel_V001 classModel) {
        out.append(indent).append(keyword).append(' ').append(members.name(classModel.name));
        appendTextChange(out, classModel.nameChange);
        appendId(out, classModel.id);
        appendChange(out, classModel.change);
        appendPosition(out, classModel.position);
        appendWidth(out, classModel.width);
        appendStyle(out, classModel.style);
        if (classModel.attributesHidden) {
            out.append(" hideattributes");
        }
        if (classModel.methodsVisibility == CompartmentVisibility_V001.HIDDEN) {
            out.append(" hidemethods");
        }
        else if (classModel.methodsVisibility == CompartmentVisibility_V001.SHOWN) {
            out.append(" showmethods");
        }
        appendStereotype(out, classModel.stereotype, classModel.stereotypeChange, classModel.stereotypeId,
            classModel.stereotypeElementChange);
        SourceText_V001.appendTaggedValues(out, classModel.taggedValues);
        if (!classModel.attributes.isEmpty() || !classModel.methods.isEmpty()) {
            out.append(" {\n");
            for (AttributeModel_V001 attribute : classModel.attributes) {
                out.append(indent).append(INDENT).append(members.attribute(attribute)).append('\n');
            }
            for (MethodModel_V001 method : classModel.methods) {
                out.append(indent).append(INDENT).append(members.method(method)).append('\n');
            }
            out.append(indent).append('}');
        }
        out.append('\n');
    }

    // ---- relations ----

    private static String arrowToken(AssociationRelationModel_V001 association) {
        if (association.fromArrow) {
            return association.toArrow ? " <->" : " <-";
        }
        return association.toArrow ? " ->" : " --";
    }

    private void appendRelation(StringBuilder out, AbstractRelationModel_V001 relation) {
        out.append(INDENT).append(relation.type.keyword());
        appendId(out, relation.id);
        appendChange(out, relation.change);
        appendStyle(out, relation.style);
        out.append(' ').append(relation.fromId);
        if (relation instanceof AssociationRelationModel_V001 association) {
            appendMultiplicity(out, association.fromMultiplicity, association.fromMultiplicityChange,
                association.fromMultiplicityPlace);
            out.append(arrowToken(association));
            appendMultiplicity(out, association.toMultiplicity, association.toMultiplicityChange,
                association.toMultiplicityPlace);
        } else {
            out.append(" ->");
        }
        out.append(' ').append(relation.toId);
        if (relation.label != null || relation.labelChange != null) {
            out.append(' ').append(quoted(relation.label == null ? "" : relation.label));
            appendTextChange(out, relation.labelChange);
            appendLabelPlace(out, relation.labelPlace);
        }
        out.append('\n');
        if (relation.route != null) {
            appendRoute(out, relation.route);
        }
    }

    private void appendMultiplicity(StringBuilder out, String multiplicity, TextChangeModel_V001 change,
                                    TextPlaceModel_V001 place) {
        if (multiplicity != null || change != null) {
            String text = multiplicity == null ? "" : multiplicity;
            out.append(' ').append(Multiplicity_V001.isBare(text) ? text : quoted(text));
            appendTextChange(out, change);
            if (place != null) {
                out.append(" at(").append(place.along).append(", ").append(place.across).append(')');
            }
        }
    }

    private void appendRoute(StringBuilder out, RouteModel_V001 route) {
        out.append(INDENT).append(INDENT).append("route ").append(anchorText(route.start));
        appendWaypoints(out, route.waypoints);
        out.append(' ').append(anchorText(route.end)).append('\n');
    }

    // ---- notes ----

    private void appendNote(StringBuilder out, NoteModel_V001 note) {
        out.append(INDENT).append("note");
        appendId(out, note.id);
        appendChange(out, note.change);
        appendPosition(out, note.position);
        appendWidth(out, note.width);
        appendStyle(out, note.style);
        out.append(' ').append(quoted(note.text));
        appendTextChange(out, note.textChange);
        out.append('\n');
    }

    // ---- anchor lines and association class links ----

    private void appendAttachLine(StringBuilder out, String keyword, AttachLineModel_V001 line) {
        out.append(INDENT).append(keyword);
        appendId(out, line.id);
        appendChange(out, line.change);
        out.append(' ').append(line.startId).append(" -- ").append(line.targetId);
        appendAttachRoute(out, line);
        out.append('\n');
    }
}

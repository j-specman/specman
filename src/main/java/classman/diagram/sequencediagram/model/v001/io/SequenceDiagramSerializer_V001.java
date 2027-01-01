package classman.diagram.sequencediagram.model.v001.io;

import classman.model.v001.shared.io.EnvelopeLine_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.io.ShapeSourceText_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.io.LinkSourceText_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagram_V001Lexer;

import java.util.HashSet;
import java.util.Set;

import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendAttachRoute;
import static classman.model.v001.shared.io.SourceText_V001.appendChange;
import static classman.model.v001.shared.io.SourceText_V001.appendId;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendSettings;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendLabelPlace;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendPosition;
import static classman.model.v001.shared.io.SourceText_V001.appendStereotype;
import static classman.model.v001.shared.io.SourceText_V001.appendTaggedValues;
import static classman.model.v001.shared.io.SourceText_V001.appendTextChange;
import static classman.model.v001.shared.io.SourceText_V001.appendStyle;
import static classman.diagram.common.model.v001.io.DiagramSourceText_V001.appendWidth;
import static classman.model.v001.shared.io.SourceText_V001.isPlainName;
import static classman.model.v001.shared.io.SourceText_V001.quoted;
import static classman.model.v001.shared.io.SourceText_V001.word;

/** Writes a sequence diagram model as text in the canonical form: reading it again gives the same model. */
public class SequenceDiagramSerializer_V001 {
    private static final String INDENT = "    ";
    private static final String ENVELOPE = EnvelopeLine_V001.of(SequenceDiagramModel_V001.class);

    private final Set<String> keywords = new HashSet<>();

    public SequenceDiagramSerializer_V001() {
        for (int type = 1; type <= SequenceDiagram_V001Lexer.VOCABULARY.getMaxTokenType(); type++) {
            String literal = SequenceDiagram_V001Lexer.VOCABULARY.getLiteralName(type);
            if (literal != null && literal.matches("'[a-z]+'")) {
                keywords.add(literal.substring(1, literal.length() - 1));
            }
        }
    }

    public String serialize(SequenceDiagramModel_V001 model) {
        StringBuilder out = new StringBuilder(ENVELOPE).append('\n');
        out.append(SequenceDiagramModel_V001.KEYWORD);
        if (model.name != null) {
            out.append(' ').append(name(model.name));
            appendTextChange(out, model.nameChange);
        }
        appendId(out, model.id);
        out.append(" {\n");
        appendSettings(out, model.settings, INDENT);
        for (AbstractElementModel_V001 element : model.elements) {
            appendElement(out, element);
        }
        return out.append("}\n").toString();
    }

    private void appendElement(StringBuilder out, AbstractElementModel_V001 element) {
        if (element instanceof LifelineModel_V001 lifeline) {
            appendLifeline(out, lifeline);
        } else if (element instanceof EventModel_V001 event) {
            appendEvent(out, event, INDENT);
        } else if (element instanceof ActivationModel_V001 activation) {
            appendActivation(out, activation);
        } else if (element instanceof SequenceNoteModel_V001 note) {
            appendNote(out, note);
        } else if (element instanceof AnchorLineModel_V001 line) {
            appendAnchorLine(out, line);
        } else if (element instanceof BoxModel_V001 box) {
            ShapeSourceText_V001.appendShape(out, "box", box, INDENT);
        } else if (element instanceof LinkModel_V001 link) {
            LinkSourceText_V001.appendLink(out, link, INDENT);
        } else {
            throw new IllegalArgumentException("Unknown diagram element: " + element.getClass().getName());
        }
    }

    private void appendEvent(StringBuilder out, EventModel_V001 event, String indent) {
        if (event instanceof MessageModel_V001 message) {
            appendMessage(out, message, indent);
        } else if (event instanceof DestroyModel_V001 destroy) {
            appendDestroy(out, destroy, indent);
        } else if (event instanceof FragmentModel_V001 fragment) {
            appendFragment(out, fragment, indent);
        } else {
            throw new IllegalArgumentException("Unknown diagram event: " + event.getClass().getName());
        }
    }

    private void appendFragment(StringBuilder out, FragmentModel_V001 fragment, String indent) {
        out.append(indent).append("fragment");
        appendId(out, fragment.id);
        appendChange(out, fragment.change);
        appendY(out, fragment.y);
        out.append(' ').append(fragment.operator.keyword);
        appendStyle(out, fragment.style);
        appendStereotype(out, fragment.stereotype, fragment.stereotypeChange, fragment.stereotypeId,
            fragment.stereotypeElementChange);
        if (fragment.text != null) {
            out.append(' ').append(quoted(fragment.text));
        }
        if (!fragment.coveredLifelineIds.isEmpty()) {
            out.append(" covers ").append(String.join(" ", fragment.coveredLifelineIds));
        }
        if (fragment.leftReach != null) {
            out.append(" left=").append(fragment.leftReach);
        }
        if (fragment.rightReach != null) {
            out.append(" right=").append(fragment.rightReach);
        }
        out.append(" {\n");
        for (OperandModel_V001 operand : fragment.operands) {
            appendOperand(out, operand, indent + INDENT);
        }
        out.append(indent).append("}\n");
    }

    private void appendOperand(StringBuilder out, OperandModel_V001 operand, String indent) {
        out.append(indent).append("operand");
        appendId(out, operand.id);
        appendChange(out, operand.change);
        if (operand.height != null) {
            out.append(" height=").append(operand.height);
        }
        if (operand.guard != null || operand.guardChange != null) {
            out.append(' ').append(quoted(operand.guard == null ? "" : operand.guard));
            appendTextChange(out, operand.guardChange);
            if (operand.guardPlace != null) {
                out.append(" at(").append(operand.guardPlace.xPercent).append("%, ")
                    .append(operand.guardPlace.yPercent).append("%)");
            }
        }
        out.append(" {\n");
        for (EventModel_V001 event : operand.events) {
            appendEvent(out, event, indent + INDENT);
        }
        out.append(indent).append("}\n");
    }

    private void appendLifeline(StringBuilder out, LifelineModel_V001 lifeline) {
        out.append(INDENT).append(lifeline.kind.keyword).append(' ').append(name(lifeline.name));
        appendTextChange(out, lifeline.nameChange);
        appendId(out, lifeline.id);
        appendChange(out, lifeline.change);
        if (lifeline.x != null) {
            out.append(" at(").append(lifeline.x).append(')');
        }
        appendWidth(out, lifeline.width);
        appendStyle(out, lifeline.style);
        appendStereotype(out, lifeline.stereotype, lifeline.stereotypeChange, lifeline.stereotypeId,
            lifeline.stereotypeElementChange);
        if (lifeline.type != null) {
            out.append(" : ").append(word(lifeline.type));
            appendTextChange(out, lifeline.typeChange);
            if (lifeline.typeId != null) {
                out.append(" type(").append(lifeline.typeId).append(')');
            }
        }
        appendTaggedValues(out, lifeline.taggedValues);
        out.append('\n');
    }

    private void appendNote(StringBuilder out, SequenceNoteModel_V001 note) {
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

    private void appendAnchorLine(StringBuilder out, AnchorLineModel_V001 line) {
        out.append(INDENT).append("anchor");
        appendId(out, line.id);
        appendChange(out, line.change);
        out.append(' ').append(line.startId).append(" -- ").append(line.targetId);
        appendAttachRoute(out, line);
        out.append('\n');
    }

    private void appendDestroy(StringBuilder out, DestroyModel_V001 destroy, String indent) {
        out.append(indent).append("destroy");
        appendId(out, destroy.id);
        appendChange(out, destroy.change);
        appendY(out, destroy.y);
        out.append(' ').append(destroy.lifelineId).append('\n');
    }

    private void appendY(StringBuilder out, Integer y) {
        if (y != null) {
            out.append(" y=").append(y);
        }
    }

    private void appendActivation(StringBuilder out, ActivationModel_V001 activation) {
        out.append(INDENT).append("activation");
        appendId(out, activation.id);
        appendChange(out, activation.change);
        out.append(' ').append(activation.lifelineId)
            .append(" from ").append(activation.fromId);
        if (activation.toId != null) {
            out.append(" to ").append(activation.toId);
            if (activation.extension > 0) {
                out.append(" extend=").append(activation.extension);
            }
        }
        out.append('\n');
    }

    private void appendMessage(StringBuilder out, MessageModel_V001 message, String indent) {
        out.append(indent).append(message.kind.keyword);
        appendId(out, message.id);
        appendChange(out, message.change);
        appendY(out, message.y);
        out.append(' ');
        appendEnd(out, message.fromId, "found", message.isFound() ? message.openEndX : null);
        out.append(" -> ");
        appendEnd(out, message.toId, "lost", message.isLost() ? message.openEndX : null);
        if (message.text != null || message.textChange != null) {
            out.append(' ').append(quoted(message.text == null ? "" : message.text));
            appendTextChange(out, message.textChange);
            appendLabelPlace(out, message.textPlace);
        }
        if (message.fromActivationId != null) {
            out.append(" leaves(").append(message.fromActivationId).append(')');
        }
        if (message.toActivationId != null) {
            out.append(" arrives(").append(message.toActivationId).append(')');
        }
        out.append('\n');
    }

    /** A lifeline by its ID, or the keyword of the open end of a lost or found message with the place of its dot. */
    private void appendEnd(StringBuilder out, String lifelineId, String openEndKeyword, Integer openEndX) {
        if (lifelineId != null) {
            out.append(lifelineId);
            return;
        }
        out.append(openEndKeyword);
        if (openEndX != null) {
            out.append(" at(").append(openEndX).append(')');
        }
    }

    /** A lifeline or diagram name: quoted if it has special characters or is a keyword. A type is written with
     * {@link classman.model.v001.shared.io.SourceText_V001#word}: keywords are fine there. */
    private String name(String name) {
        return isPlainName(name) && !keywords.contains(name) ? name : quoted(name);
    }
}

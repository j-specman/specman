package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.function.Consumer;

/** Writes into the model which activation each end of each message hangs at, where the message doesn't name it yet. The
 * layout derives it (the activation which the message starts or ends, else the innermost one at the y of the arrow),
 * which is right until something moves. Which activation an arrow belongs to is content, so the file says it, and the
 * user's arrangement doesn't change its meaning later. The activation which gets named gets an ID if it has none. The
 * ends which have no activation (the dot of a lost or found message, the end of a create or a delete) and the ends where
 * none is, stay unnamed. The layout doesn't change by this: a named end meets the bar it met before. */
final class ActivationAssignments {
    private ActivationAssignments() {
    }

    /** @param layout the layout of the model
     * @param ensureId gives an element an ID if it has none */
    static void complete(SequenceDiagramLayout layout, Consumer<AbstractElementModel_V001> ensureId) {
        for (MessageArea area : layout.messageAreas) {
            MessageModel_V001 message = area.message;
            if (message.fromId != null && message.fromActivationId == null) {
                message.fromActivationId = idOfActivation(layout.activationOf(message, true), ensureId);
            }
            if (message.toId != null && message.toActivationId == null && !message.kind.endsAtMiddleOfLifeline()) {
                message.toActivationId = idOfActivation(layout.activationOf(message, false), ensureId);
            }
        }
    }

    private static String idOfActivation(ActivationArea bar, Consumer<AbstractElementModel_V001> ensureId) {
        if (bar == null) {
            return null;
        }
        ensureId.accept(bar.activation);
        return bar.activation.id;
    }
}

package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/** What the editor adds to a new message so that it ends at bars: a short activation at each of its lifelines where no
 * bar is at the row of the message. The user stretches such a bar afterwards. The end of a create at the head of its
 * lifeline, the end of a delete at the X of its lifeline and the dot of a lost or found message get none. */
final class ImplicitActivations {
    private ImplicitActivations() {
    }

    /** @param layout the layout of the diagram which holds the message
     * @return the activations to add, without IDs and change marks, in the order from, to; each starts and ends at the
     * message */
    static List<ActivationModel_V001> forNewMessage(MessageModel_V001 message, SequenceDiagramLayout layout) {
        double y = layout.areaOf(message).arrowY;
        List<ActivationModel_V001> activations = new ArrayList<>();
        addIfUncovered(activations, message, message.fromId, y, layout);
        boolean endsAtMiddleOfLifeline = message.kind == MessageKind_V001.CREATE || message.kind == MessageKind_V001.DELETE;
        if (!endsAtMiddleOfLifeline) {
            addIfUncovered(activations, message, message.toId, y, layout);
        }
        return activations;
    }

    private static void addIfUncovered(List<ActivationModel_V001> activations, MessageModel_V001 message,
                                       String lifelineId, double y, SequenceDiagramLayout layout) {
        if (lifelineId != null && !layout.hasBarAt(lifelineId, y)) {
            activations.add(new ActivationModel_V001(lifelineId, message.id, message.id));
        }
    }
}

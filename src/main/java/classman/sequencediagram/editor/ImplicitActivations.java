package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the editor adds to a new message so that it ends at bars: a short activation at each of its lifelines where no
 * bar is at the row of the message. The user stretches such a bar afterwards. The end of a create at the head of its
 * lifeline, the end of a delete at the X of its lifeline and the dot of a lost or found message get none. A return which
 * answers a call doesn't get short bars where the call made one, it lets those bars reach down to it. */
final class ImplicitActivations {
    private ImplicitActivations() {
    }

    /** Lets the bar which the call that the new return answers made at a lifeline of the return reach down to the return,
     * where no bar is at its row yet. A bar which stretches further than its call isn't touched. While changes are
     * tracked only a bar which a change set has added is extended: rejecting the return would delete it, and with it the
     * bar of an older call.
     * @param message the new message, which is in the model and in the layout
     * @param changeSet the change set which tracks the changes, null if none does
     * @return the IDs of the lifelines whose bar has been extended */
    static Set<String> extendBarsOfAnsweredCall(MessageModel_V001 message, SequenceDiagramModel_V001 model,
                                                SequenceDiagramLayout layout, String changeSet) {
        Set<String> extended = new HashSet<>();
        MessageModel_V001 call = message.kind == MessageKind_V001.RETURN
            ? ReturnedCall.answeredBy(message, model.messages()) : null;
        if (call == null || call.id == null) {
            return extended;
        }
        double y = layout.areaOf(message).arrowY;
        for (String lifelineId : new String[] {message.fromId, message.toId}) {
            if (lifelineId == null || layout.hasBarAt(lifelineId, y)) {
                continue;
            }
            ActivationModel_V001 bar = shortBarOfCall(model.activations(), call, lifelineId);
            if (bar != null && (changeSet == null || bar.change != null)) {
                bar.toId = message.id;
                bar.extension = 0;
                extended.add(lifelineId);
            }
        }
        return extended;
    }

    private static ActivationModel_V001 shortBarOfCall(List<ActivationModel_V001> activations, MessageModel_V001 call,
                                                       String lifelineId) {
        for (ActivationModel_V001 activation : activations) {
            if (activation.lifelineId.equals(lifelineId) && call.id.equals(activation.fromId)
                && call.id.equals(activation.toId)) {
                return activation;
            }
        }
        return null;
    }

    /** @param layout the layout of the diagram which holds the message
     * @param barred the IDs of the lifelines which have a bar at the message already, by {@link #extendBarsOfAnsweredCall}
     * @return the activations to add, without IDs and change marks, in the order from, to; each starts and ends at the
     * message */
    static List<ActivationModel_V001> forNewMessage(MessageModel_V001 message, SequenceDiagramLayout layout,
                                                    Set<String> barred) {
        double y = layout.areaOf(message).arrowY;
        List<ActivationModel_V001> activations = new ArrayList<>();
        addIfUncovered(activations, message, message.fromId, y, layout, barred);
        boolean endsAtMiddleOfLifeline = message.kind == MessageKind_V001.CREATE || message.kind == MessageKind_V001.DELETE;
        if (!endsAtMiddleOfLifeline) {
            addIfUncovered(activations, message, message.toId, y, layout, barred);
        }
        return activations;
    }

    private static void addIfUncovered(List<ActivationModel_V001> activations, MessageModel_V001 message,
                                       String lifelineId, double y, SequenceDiagramLayout layout, Set<String> barred) {
        if (lifelineId != null && !barred.contains(lifelineId) && !layout.hasBarAt(lifelineId, y)) {
            activations.add(new ActivationModel_V001(lifelineId, message.id, message.id));
        }
    }
}

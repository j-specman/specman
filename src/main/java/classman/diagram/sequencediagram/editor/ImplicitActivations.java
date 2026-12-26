package classman.diagram.sequencediagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** What the editor adds to a new message so that it ends at bars: a short activation at each of its lifelines where no
 * bar is at the row of the message. The user stretches such a bar afterwards. The end of a create at the head of its
 * lifeline, the end of a delete at the X of its lifeline and the dot of a lost or found message get none. A return gets no
 * short bar at its end: it ends at the bar its call left, see {@link ReturnTarget}, which reaches down to it. */
final class ImplicitActivations {
    private ImplicitActivations() {
    }

    /** Makes the return end at the bar it goes back to: names the bar at its end, and lets the bar reach down to the
     * return if it doesn't. A bar which reaches further isn't touched. While changes are tracked only a bar which a change
     * set has added is extended, because rejecting the return would delete it, and with it the bar of an older call: the
     * return gets a short bar of its own then.
     * @param message the new return, which is in the model and in the layout
     * @param target the bar the return goes back to
     * @param changeSet the change set which tracks the changes, null if none does
     * @param ensureId gives the bar an ID if it has none
     * @return the IDs of the lifelines which have a bar at the end of the return now */
    static Set<String> reachTargetOfReturn(MessageModel_V001 message, ActivationArea target, SequenceDiagramLayout layout,
                                           String changeSet, Consumer<AbstractElementModel_V001> ensureId) {
        double y = layout.areaOf(message).arrowY;
        ActivationModel_V001 activation = target.activation;
        boolean reaches = target.bar.getMaxY() >= y;
        if (!reaches && changeSet != null && activation.change == null) {
            return Set.of();
        }
        if (!reaches) {
            activation.toId = message.id;
            activation.extension = 0;
        }
        ensureId.accept(activation);
        message.toActivationId = activation.id;
        return Set.of(activation.lifelineId);
    }

    /** @param layout the layout of the diagram which holds the message
     * @param barred the IDs of the lifelines which need no bar at the message: those which have one by
     * {@link #reachTargetOfReturn}, and those where a dragged message stays in its bar
     * @return the activations to add, without IDs and change marks, in the order from, to; each starts and ends at the
     * message */
    static List<ActivationModel_V001> forNewMessage(MessageModel_V001 message, SequenceDiagramLayout layout,
                                                    Set<String> barred) {
        double y = layout.areaOf(message).arrowY;
        List<ActivationModel_V001> activations = new ArrayList<>();
        addIfUncovered(activations, message, message.fromId, y, layout, barred);
        if (startsNestedActivation(message)) {
            if (!barred.contains(message.toId)) {
                activations.add(new ActivationModel_V001(message.toId, message.id, message.id));
            }
        }
        else if (!message.kind.endsAtMiddleOfLifeline()) {
            addIfUncovered(activations, message, message.toId, y, layout, barred);
        }
        return activations;
    }

    /** @return the same activations as {@link #forNewMessage}, each given its ID and change mark by newBars */
    static List<ActivationModel_V001> preparedForNewMessage(MessageModel_V001 message, SequenceDiagramLayout layout,
                                                            Set<String> barred, NewBars newBars) {
        List<ActivationModel_V001> activations = forNewMessage(message, layout, barred);
        for (ActivationModel_V001 activation : activations) {
            newBars.prepare(activation);
        }
        return activations;
    }

    /** @return true for a synchronous call: it can't enter the activation which is running at its target, it starts a bar
     * of its own there, nested in the running one (rules 4 and 9 of the editor specification) */
    static boolean startsNestedActivation(MessageModel_V001 message) {
        return message.kind == MessageKind_V001.MESSAGE && message.toId != null;
    }

    private static void addIfUncovered(List<ActivationModel_V001> activations, MessageModel_V001 message,
                                       String lifelineId, double y, SequenceDiagramLayout layout, Set<String> barred) {
        if (lifelineId != null && !barred.contains(lifelineId) && !layout.hasBarAt(lifelineId, y)) {
            activations.add(new ActivationModel_V001(lifelineId, message.id, message.id));
        }
    }
}

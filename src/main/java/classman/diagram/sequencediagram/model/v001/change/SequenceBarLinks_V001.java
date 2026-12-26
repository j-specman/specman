package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Which messages are linked with a bar, as the model says it: the one which starts it, the one which ends it and every
 * message which names it at one of its ends. The editor writes these names for every end, see ActivationAssignments. */
public final class SequenceBarLinks_V001 {
    private SequenceBarLinks_V001() {
    }

    /** @return the ID of the last message which isn't ignored and names the bar at one of its ends, behind the one which
     * starts the bar; the ID of the one which starts it if there is none */
    public static String lastMessageAt(ActivationModel_V001 bar, List<MessageModel_V001> messages,
                                       Predicate<MessageModel_V001> isIgnored) {
        String last = bar.fromId;
        boolean isStarted = false;
        for (MessageModel_V001 message : messages) {
            if (isIgnored.test(message) || message.id == null) {
                continue;
            }
            if (message.id.equals(bar.fromId)) {
                isStarted = true;
            }
            else if (isStarted && bar.id != null
                && (bar.id.equals(message.fromActivationId) || bar.id.equals(message.toActivationId))) {
                last = message.id;
            }
        }
        return last;
    }

    /** @return the messages linked with the bar in the order of the time */
    public static List<MessageModel_V001> linkedMessages(SequenceDiagramModel_V001 model, ActivationModel_V001 bar) {
        List<MessageModel_V001> linked = new ArrayList<>();
        for (MessageModel_V001 message : model.messages()) {
            boolean isNamed = bar.id != null
                && (bar.id.equals(message.fromActivationId) || bar.id.equals(message.toActivationId));
            boolean isStartOrEnd = message.id != null && (message.id.equals(bar.fromId) || message.id.equals(bar.toId));
            if (isNamed || isStartOrEnd) {
                linked.add(message);
            }
        }
        return linked;
    }

    /** @return the bars which the message starts */
    static List<ActivationModel_V001> startedBy(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
        List<ActivationModel_V001> started = new ArrayList<>();
        for (ActivationModel_V001 bar : model.activations()) {
            if (message.id != null && message.id.equals(bar.fromId)) {
                started.add(bar);
            }
        }
        return started;
    }

    /** @return true if the message starts the bar at its arrival, which is the case for every message which arrives at the
     * lifeline of the bar, a self message included: it leaves one bar and starts another. Else it starts the bar at its
     * departure. */
    static boolean startsAtTarget(ActivationModel_V001 bar, MessageModel_V001 message) {
        return bar.lifelineId.equals(message.toId);
    }
}

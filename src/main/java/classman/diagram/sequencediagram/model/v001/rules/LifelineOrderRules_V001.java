package classman.diagram.sequencediagram.model.v001.rules;

import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The order of the events at a lifeline: a create is the first message which touches its lifeline, and a delete or destroy
 * is the last event which touches it. */
final class LifelineOrderRules_V001 {

    private LifelineOrderRules_V001() {
    }

    static void check(SequenceDiagramModel_V001 model, List<RuleViolation_V001> violations) {
        Set<String> started = new HashSet<>();
        Set<String> ended = new HashSet<>();
        for (EventModel_V001 event : model.timeline()) {
            if (event instanceof MessageModel_V001 message) {
                checkMessage(message, started, ended, violations);
            } else if (event instanceof DestroyModel_V001 destroy) {
                touch(destroy.lifelineId, event, started, ended, violations);
                ended.add(destroy.lifelineId);
            }
        }
    }

    private static void checkMessage(MessageModel_V001 message, Set<String> started, Set<String> ended,
                                     List<RuleViolation_V001> violations) {
        if (message.kind == MessageKind_V001.CREATE && started.contains(message.toId)) {
            violations.add(new RuleViolation_V001(SequenceRule_V001.CREATE_NOT_FIRST, message.id,
                "The lifeline " + message.toId + " is constructed by a create, but an earlier message touches it"));
        }
        for (String lifelineId : new String[] {message.fromId, message.toId}) {
            if (lifelineId != null) {
                touch(lifelineId, message, started, ended, violations);
            }
        }
        if (message.kind == MessageKind_V001.DELETE) {
            ended.add(message.toId);
        }
    }

    private static void touch(String lifelineId, EventModel_V001 event, Set<String> started, Set<String> ended,
                              List<RuleViolation_V001> violations) {
        if (ended.contains(lifelineId)) {
            violations.add(new RuleViolation_V001(SequenceRule_V001.TOUCH_AFTER_END, event.id,
                "The lifeline " + lifelineId + " is destroyed by a delete or destroy, but a later event touches it"));
        }
        started.add(lifelineId);
    }
}

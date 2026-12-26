package classman.diagram.sequencediagram.model.v001.rules;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.List;

/** The rules for one message alone: which kinds can go from a lifeline to itself, and the activations which the ends name. */
final class MessageRules_V001 {

    private MessageRules_V001() {
    }

    static void check(SequenceDiagramModel_V001 model, List<RuleViolation_V001> violations) {
        for (MessageModel_V001 message : model.messages()) {
            if (message.isSelf() && !message.kind.canBeSelfMessage()) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.SELF_MESSAGE_KIND, message.id,
                    "A " + message.kind.keyword + " from the lifeline " + message.fromId
                        + " to itself isn't possible, only a message or an async can leave a lifeline and come back to it"));
            }
            checkEnd(model, message, message.fromActivationId, message.fromId, true, violations);
            checkEnd(model, message, message.toActivationId, message.toId, !message.kind.endsAtMiddleOfLifeline(),
                violations);
        }
    }

    /** An end which names its activation: the activation must exist and stand on the lifeline of that end. A lost or found
     * end and the end of a create or a delete have no activation. */
    private static void checkEnd(SequenceDiagramModel_V001 model, MessageModel_V001 message, String activationId,
                                 String lifelineId, boolean canHaveActivation, List<RuleViolation_V001> violations) {
        if (activationId == null) {
            return;
        }
        if (lifelineId == null || !canHaveActivation) {
            violations.add(new RuleViolation_V001(SequenceRule_V001.ACTIVATION_AT_END_WITHOUT_ACTIVATION, message.id,
                "A " + message.kind.keyword + " names the activation " + activationId + " at an end which has no activation:"
                    + " the dot of a lost or found message, or the end of a create or a delete"));
            return;
        }
        for (ActivationModel_V001 activation : model.activations()) {
            if (activationId.equals(activation.id)) {
                if (!lifelineId.equals(activation.lifelineId)) {
                    violations.add(new RuleViolation_V001(SequenceRule_V001.ACTIVATION_ON_OTHER_LIFELINE, message.id,
                        "The activation " + activationId + " stands on the lifeline " + activation.lifelineId + ", but a "
                            + message.kind.keyword + " names it at its end on the lifeline " + lifelineId));
                }
                return;
            }
        }
        violations.add(new RuleViolation_V001(SequenceRule_V001.ACTIVATION_UNKNOWN, message.id,
            "The diagram has no activation with the ID " + activationId + ", a message refers to it"));
    }
}

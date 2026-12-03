package classman.sequencediagram.model.v001.rules;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The rules for returns at an activation, as far as the messages name their activations: an activation has at most one
 * outgoing return, and the return which ends it is the last message which hangs at it. */
final class ReturnRules_V001 {

    private ReturnRules_V001() {
    }

    static void check(SequenceDiagramModel_V001 model, List<RuleViolation_V001> violations) {
        List<MessageModel_V001> messages = model.messages();
        checkOnlyOneReturn(messages, violations);
        for (ActivationModel_V001 activation : model.activations()) {
            checkNothingAfterReturn(activation, messages, violations);
        }
    }

    private static void checkOnlyOneReturn(List<MessageModel_V001> messages, List<RuleViolation_V001> violations) {
        Set<String> returning = new HashSet<>();
        for (MessageModel_V001 message : messages) {
            if (message.kind == MessageKind_V001.RETURN && message.fromActivationId != null
                && !returning.add(message.fromActivationId)) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.SECOND_RETURN, message.id,
                    "The activation " + message.fromActivationId + " has a return already"));
            }
        }
    }

    private static void checkNothingAfterReturn(ActivationModel_V001 activation, List<MessageModel_V001> messages,
                                                List<RuleViolation_V001> violations) {
        boolean isEnded = false;
        for (MessageModel_V001 message : messages) {
            boolean hangsAtIt = activation.id != null
                && (activation.id.equals(message.fromActivationId) || activation.id.equals(message.toActivationId));
            if (isEnded && hangsAtIt) {
                violations.add(new RuleViolation_V001(SequenceRule_V001.MESSAGE_AFTER_RETURN, message.id,
                    "A message hangs at the activation " + activation.id + " after the return which ends it"));
            }
            if (message.id != null && message.id.equals(activation.toId) && message.kind == MessageKind_V001.RETURN) {
                isEnded = true;
            }
        }
    }
}

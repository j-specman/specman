package classman.diagram.sequencediagram.model.v001;

import java.util.ArrayList;
import java.util.List;

/** Which call a return answers: the latest call in the opposite direction which no return has answered yet, so calls
 * and returns nest like brackets. Only a message of the kind message is a call, an async message gets no answer. */
public final class ReturnedCall_V001 {
    private ReturnedCall_V001() {
    }

    /** @param messages the messages of the diagram in the order of the time, which hold the return
     * @return the call which the return answers, null if there is none */
    public static MessageModel_V001 answeredBy(MessageModel_V001 returnMessage, List<MessageModel_V001> messages) {
        List<MessageModel_V001> open = new ArrayList<>();
        for (MessageModel_V001 message : messages) {
            if (message == returnMessage) {
                return lastCallAnsweredBy(message, open);
            }
            if (message.kind == MessageKind_V001.MESSAGE) {
                open.add(message);
            }
            else if (message.kind == MessageKind_V001.RETURN) {
                MessageModel_V001 answered = lastCallAnsweredBy(message, open);
                open.remove(answered);
            }
        }
        return null;
    }

    private static MessageModel_V001 lastCallAnsweredBy(MessageModel_V001 returnMessage, List<MessageModel_V001> open) {
        for (int i = open.size() - 1; i >= 0; i--) {
            MessageModel_V001 call = open.get(i);
            if (call.fromId != null && call.fromId.equals(returnMessage.toId)
                && call.toId != null && call.toId.equals(returnMessage.fromId)) {
                return call;
            }
        }
        return null;
    }
}

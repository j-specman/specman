package classman.sequencediagram.model.v001.change;

import classman.common.editor.ElementIds;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.ReturnedCall_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Completes the activations of a diagram which only has messages, as an agent writes it, by the call stack: a synchronous
 * message arriving at a lifeline starts an activation there, which a return from that lifeline to the caller ends. A call
 * which no return answers keeps its activation until its caller sends something else, which means the call is over, or
 * for ever. A call from a lifeline to itself starts a short activation. An async message, which starts none, arrives at
 * the innermost running activation, at a lifeline which has none it gets a short one. A lifeline which sends a message
 * without any running activation sends it from no activation. Then every end of every message names its activation
 * ({@code leaves}, {@code arrives}), as the editor writes it.
 * What the file says stays: a named end, and an activation which starts at the call, are taken as they are.
 */
public final class SequenceActivationCompleter_V001 {
    private final ElementIds ids;
    private SequenceDiagramModel_V001 model;
    private List<MessageModel_V001> messages;
    private Map<MessageModel_V001, MessageModel_V001> answers;
    private final List<Bar> bars = new ArrayList<>();

    public SequenceActivationCompleter_V001(ElementIds ids) {
        this.ids = ids;
    }

    /** Adds the missing activations to the model and names the activation of every message end which has one. */
    public void complete(SequenceDiagramModel_V001 model) {
        this.model = model;
        this.messages = model.messages();
        this.answers = answersOfCalls();
        this.bars.clear();
        addExistingBars();
        for (int k = 0; k < messages.size(); k++) {
            completeMessage(messages.get(k), k);
        }
        finishUnanswered();
    }

    /** One activation: where it runs in the order of the messages, and whether this completer made it. */
    private static final class Bar {
        final ActivationModel_V001 activation;
        final int start;
        int end;
        final boolean isNew;
        /** The index of the last message which hangs at the bar, which ends a bar of an unanswered call. */
        int lastUse;
        /** The lifeline of the unanswered call which started the bar, null if the call is answered or isn't a call. */
        final String unansweredCaller;

        Bar(ActivationModel_V001 activation, int start, int end, boolean isNew, String unansweredCaller) {
            this.activation = activation;
            this.start = start;
            this.end = end;
            this.isNew = isNew;
            this.lastUse = start;
            this.unansweredCaller = unansweredCaller;
        }

        boolean covers(int index) {
            return start <= index && index <= end;
        }
    }

    private Map<MessageModel_V001, MessageModel_V001> answersOfCalls() {
        Map<MessageModel_V001, MessageModel_V001> result = new HashMap<>();
        for (MessageModel_V001 message : messages) {
            if (message.kind == MessageKind_V001.RETURN) {
                MessageModel_V001 call = ReturnedCall_V001.answeredBy(message, messages);
                if (call != null) {
                    result.put(call, message);
                }
            }
        }
        return result;
    }

    private void addExistingBars() {
        for (ActivationModel_V001 activation : model.activations()) {
            int start = indexOf(activation.fromId);
            int end = activation.toId == null ? Integer.MAX_VALUE : indexOf(activation.toId);
            if (start >= 0 && end >= start) {
                bars.add(new Bar(activation, start, end, false, null));
            }
        }
    }

    private int indexOf(String messageId) {
        for (int i = 0; i < messages.size(); i++) {
            if (messageId != null && messageId.equals(messages.get(i).id)) {
                return i;
            }
        }
        return -1;
    }

    private void completeMessage(MessageModel_V001 message, int k) {
        if (message.fromId != null) {
            closeUnansweredCallsOf(message.fromId, k);
            Bar source = message.kind == MessageKind_V001.RETURN
                ? barOfAnsweredCall(message, k) : innermostCovering(message.fromId, k);
            if (message.fromActivationId == null && source != null) {
                message.fromActivationId = idOf(source, k);
            }
        }
        if (message.toId == null || message.kind.endsAtMiddleOfLifeline() || message.toActivationId != null) {
            return;
        }
        Bar target = switch (message.kind) {
            case MESSAGE -> barStartedBy(message, k);
            case ASYNC -> runningOrShortBar(message, k);
            default -> innermostCovering(message.toId, k);
        };
        if (target != null) {
            message.toActivationId = idOf(target, k);
        }
    }

    /** The innermost running activation at the target of an async message, which starts none; a short one if none runs. */
    private Bar runningOrShortBar(MessageModel_V001 async, int k) {
        Bar running = innermostCovering(async.toId, k);
        return running != null ? running : newBar(async, k, k, null);
    }

    /** A message which leaves a lifeline ends the calls which that lifeline made and nothing answered: it was waiting for
     * them, so they are over. */
    private void closeUnansweredCallsOf(String lifelineId, int k) {
        for (Bar bar : bars) {
            if (bar.isNew && lifelineId.equals(bar.unansweredCaller) && bar.start < k && bar.end == Integer.MAX_VALUE) {
                bar.end = bar.lastUse;
            }
        }
    }

    /** The activation which the call starts at its target: the one the file has, else a new one which a return ends. A
     * call to the lifeline it leaves has a short one. */
    private Bar barStartedBy(MessageModel_V001 call, int k) {
        for (Bar bar : bars) {
            if (bar.start == k && call.toId.equals(bar.activation.lifelineId)) {
                return bar;
            }
        }
        MessageModel_V001 answer = answers.get(call);
        if (call.isSelf()) {
            return newBar(call, k, k, null);
        }
        if (answer != null) {
            return newBar(call, k, messages.indexOf(answer), null);
        }
        return newBar(call, k, Integer.MAX_VALUE, call.fromId);
    }

    /** The activation which the return ends: the one which the call it answers started, else the innermost running one. */
    private Bar barOfAnsweredCall(MessageModel_V001 returnMessage, int k) {
        MessageModel_V001 call = ReturnedCall_V001.answeredBy(returnMessage, messages);
        int callIndex = call == null ? -1 : messages.indexOf(call);
        for (Bar bar : bars) {
            if (bar.start == callIndex && returnMessage.fromId.equals(bar.activation.lifelineId)) {
                return bar;
            }
        }
        return innermostCovering(returnMessage.fromId, k);
    }

    private Bar innermostCovering(String lifelineId, int k) {
        Bar innermost = null;
        for (Bar bar : bars) {
            if (lifelineId.equals(bar.activation.lifelineId) && bar.covers(k)
                && (innermost == null || bar.start >= innermost.start)) {
                innermost = bar;
            }
        }
        return innermost;
    }

    private Bar newBar(MessageModel_V001 start, int startIndex, int end, String unansweredCaller) {
        ActivationModel_V001 activation = new ActivationModel_V001(start.toId, giveId(start), null);
        if (end != Integer.MAX_VALUE) {
            activation.toId = giveId(messages.get(end));
        }
        model.elements.add(activation);
        Bar bar = new Bar(activation, startIndex, end, true, unansweredCaller);
        bars.add(bar);
        return bar;
    }

    private String idOf(Bar bar, int k) {
        bar.lastUse = Math.max(bar.lastUse, k);
        return giveId(bar.activation);
    }

    /** The bars of unanswered calls which are still open end at the last message which hangs at them. */
    private void finishUnanswered() {
        for (Bar bar : bars) {
            if (bar.isNew && bar.activation.toId == null) {
                bar.activation.toId = giveId(messages.get(bar.lastUse));
            }
        }
    }

    private String giveId(AbstractElementModel_V001 element) {
        if (element.id == null) {
            element.id = ids.newIdNotIn(takenIds());
        }
        return element.id;
    }

    private Set<String> takenIds() {
        Set<String> taken = new HashSet<>();
        if (model.id != null) {
            taken.add(model.id);
        }
        for (AbstractElementModel_V001 element : model.elements) {
            if (element.id != null) {
                taken.add(element.id);
            }
        }
        return taken;
    }
}

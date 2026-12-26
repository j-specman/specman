package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * What goes when messages or bars go. A bar which the user deletes takes all the messages with it which are linked with it
 * (rule 13 of the editor specification), and those which start bars at their arrival take these along in turn, so the
 * deletion runs down the chain of starting messages. A message which goes is never followed down a chain: a bar which it
 * starts, at its arrival or at its departure, goes with it only if no other message is linked with it; else it stays and
 * the topmost remaining message takes over the role of the starting one, see {@link SequenceChangeResolver_V001}. Bars
 * which stand in a causal chain only indirectly, without starting messages in between, stay.
 */
final class SequenceDeletionCascade_V001 {
    private final SequenceDiagramModel_V001 model;
    private final Set<AbstractElementModel_V001> going = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<AbstractElementModel_V001> order = new ArrayList<>();

    SequenceDeletionCascade_V001(SequenceDiagramModel_V001 model) {
        this.model = model;
    }

    /** @param seeds the elements which go anyway: what is not a bar goes alone, a bar takes its messages along
     * @return the seeds and everything which goes with them, each once, the seeds first */
    List<AbstractElementModel_V001> of(Collection<? extends AbstractElementModel_V001> seeds) {
        for (AbstractElementModel_V001 seed : seeds) {
            if (!(seed instanceof ActivationModel_V001)) {
                take(seed);
            }
        }
        for (AbstractElementModel_V001 seed : seeds) {
            if (seed instanceof ActivationModel_V001 bar) {
                addBar(bar);
            }
        }
        for (MessageModel_V001 message : new ArrayList<>(model.messages())) {
            if (going.contains(message)) {
                addStartedBarsWithoutMessages(message);
            }
        }
        return order;
    }

    private boolean take(AbstractElementModel_V001 element) {
        if (!going.add(element)) {
            return false;
        }
        order.add(element);
        return true;
    }

    private void addBar(ActivationModel_V001 bar) {
        if (take(bar)) {
            SequenceBarLinks_V001.linkedMessages(model, bar).forEach(this::addMessageOfGoingBar);
        }
    }

    private void addMessageOfGoingBar(MessageModel_V001 message) {
        if (take(message)) {
            for (ActivationModel_V001 bar : SequenceBarLinks_V001.startedBy(model, message)) {
                if (SequenceBarLinks_V001.startsAtTarget(bar, message)) {
                    addBar(bar);
                }
            }
        }
    }

    private void addStartedBarsWithoutMessages(MessageModel_V001 message) {
        for (ActivationModel_V001 bar : SequenceBarLinks_V001.startedBy(model, message)) {
            boolean hasOtherMessages = SequenceBarLinks_V001.linkedMessages(model, bar).stream()
                .anyMatch(linked -> !going.contains(linked));
            if (!going.contains(bar) && !hasOtherMessages) {
                addBar(bar);
            }
        }
    }
}

package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.AnchorLineModel_V001;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.ChangeType_V001;
import classman.common.model.v001.change.AbstractElementDeleter_V001;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Deletes a lifeline, a message, a note, an activation or an anchor line from a sequence diagram, together with what hangs on it: the
 * messages and destroys which start or end at a lifeline, the activations which stand on a lifeline or start or end at a
 * message which goes, and the anchor lines which start or end at a note, lifeline or message
 * which goes. A fragment or an operand takes everything inside of it along, and the last operand takes the fragment.
 * See {@link AbstractElementDeleter_V001} for the rules with and without change tracking.
 */
public class SequenceElementDeleter_V001
    extends AbstractElementDeleter_V001<SequenceDiagramModel_V001, AbstractElementModel_V001> {
    private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

    @Override
    protected void accept(SequenceDiagramModel_V001 model, String changeSet) {
        resolver.accept(model, changeSet);
    }

    /** Deletes the activation with the messages which start or end at its bar, and what hangs on them: the other bars of
     * those messages and their anchor lines. The model is changed in place. */
    public void delete(SequenceDiagramModel_V001 model, ActivationModel_V001 activation,
                       List<MessageModel_V001> attached) {
        for (MessageModel_V001 message : attached) {
            message.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        }
        delete(model, activation);
    }

    /** Like {@link #delete(SequenceDiagramModel_V001, ActivationModel_V001, List)}, with change tracking, see
     * {@link #delete(SequenceDiagramModel_V001, AbstractElementModel_V001, String)}. */
    public void delete(SequenceDiagramModel_V001 model, ActivationModel_V001 activation,
                       List<MessageModel_V001> attached, String changeSet) {
        for (MessageModel_V001 message : attached) {
            delete(model, message, changeSet);
        }
        delete(model, activation, changeSet);
    }

    /** The element, for a lifeline the messages which start or end at it, and the anchor lines of all of them. */
    @Override
    protected List<AbstractElementModel_V001> goingWith(SequenceDiagramModel_V001 model,
                                                        AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> going = new ArrayList<>();
        AbstractElementModel_V001 root = goingRoot(model, element);
        going.add(root);
        going.addAll(contentsOf(root));
        if (element instanceof LifelineModel_V001 lifeline && lifeline.id != null) {
            for (MessageModel_V001 message : model.messages()) {
                if (message.endsAt(lifeline.id)) {
                    going.add(message);
                }
            }
            for (DestroyModel_V001 destroy : model.destroys()) {
                if (lifeline.id.equals(destroy.lifelineId)) {
                    going.add(destroy);
                }
            }
            for (FragmentModel_V001 fragment : model.fragments()) {
                if (fragment.spansOnly(List.of(lifeline.id))) {
                    going.add(fragment);
                    going.addAll(fragment.contents());
                }
            }
        }
        List<String> goingIds = going.stream().map(goingElement -> goingElement.id).filter(Objects::nonNull).toList();
        for (ActivationModel_V001 activation : model.activations()) {
            if (activation != element && activation.refersToOneOf(goingIds)) {
                going.add(activation);
            }
        }
        for (AnchorLineModel_V001 line : model.anchorLines()) {
            if (line != element && line.refersToOneOf(goingIds)) {
                going.add(line);
            }
        }
        return going;
    }

    /** The element, but the fragment for the last operand which doesn't go yet: a fragment can't stay without an operand. */
    private AbstractElementModel_V001 goingRoot(SequenceDiagramModel_V001 model, AbstractElementModel_V001 element) {
        if (element instanceof OperandModel_V001 operand) {
            for (FragmentModel_V001 fragment : model.fragments()) {
                if (fragment.operands.contains(operand)
                    && fragment.operands.stream().allMatch(other -> other == operand || other.isRemoved())) {
                    return fragment;
                }
            }
        }
        return element;
    }

    private List<AbstractElementModel_V001> contentsOf(AbstractElementModel_V001 element) {
        if (element instanceof FragmentModel_V001 fragment) {
            return fragment.contents();
        }
        if (element instanceof OperandModel_V001 operand) {
            return operand.contents();
        }
        return List.of();
    }
}

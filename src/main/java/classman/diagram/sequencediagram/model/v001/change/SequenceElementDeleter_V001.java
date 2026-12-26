package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.common.model.v001.change.AbstractElementDeleter_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Deletes a lifeline, a message, a note, an activation or an anchor line from a sequence diagram, together with what hangs on it: the
 * messages and destroys which start or end at a lifeline, the activations which stand on a lifeline, and the anchor lines
 * which start or end at a note, lifeline or message which goes. A bar takes the messages linked with it along, and a
 * message the bar which it starts, see {@link SequenceDeletionCascade_V001}. A bar whose end message goes stays and ends
 * earlier, a bar whose starting message goes at its departure may stay, see {@link SequenceChangeResolver_V001}.
 * A fragment or an operand takes everything inside of it along, and the last operand takes the fragment.
 * See {@link AbstractElementDeleter_V001} for the rules with and without change tracking.
 */
public class SequenceElementDeleter_V001
    extends AbstractElementDeleter_V001<SequenceDiagramModel_V001, AbstractElementModel_V001> {
    private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

    @Override
    protected void accept(SequenceDiagramModel_V001 model, String changeSet) {
        resolver.accept(model, changeSet);
    }

    /** Removes the element and everything which goes with it, which is more than the element itself: the messages of a
     * bar, the bars which a message starts. */
    @Override
    public void delete(SequenceDiagramModel_V001 model, AbstractElementModel_V001 element) {
        for (AbstractElementModel_V001 going : goingWith(model, element)) {
            going.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        }
        accept(model, DELETING);
    }

    /** The element, for a lifeline the messages which start or end at it, and the anchor lines of all of them. */
    @Override
    protected List<AbstractElementModel_V001> goingWith(SequenceDiagramModel_V001 model,
                                                        AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> seeds = new ArrayList<>();
        AbstractElementModel_V001 root = goingRoot(model, element);
        seeds.add(root);
        seeds.addAll(contentsOf(root));
        if (element instanceof LifelineModel_V001 lifeline && lifeline.id != null) {
            addGoingWithLifeline(model, lifeline, seeds);
        }
        List<String> seedIds = seeds.stream().map(seed -> seed.id).filter(Objects::nonNull).toList();
        for (ActivationModel_V001 activation : model.activations()) {
            if (activation != element && seedIds.contains(activation.lifelineId)) {
                seeds.add(activation);
            }
        }
        List<AbstractElementModel_V001> going = new SequenceDeletionCascade_V001(model).of(seeds);
        List<String> goingIds = going.stream().map(goingElement -> goingElement.id).filter(Objects::nonNull).toList();
        for (AnchorLineModel_V001 line : model.anchorLines()) {
            if (line != element && line.refersToOneOf(goingIds)) {
                going.add(line);
            }
        }
        return going;
    }

    private void addGoingWithLifeline(SequenceDiagramModel_V001 model, LifelineModel_V001 lifeline,
                                      List<AbstractElementModel_V001> going) {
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

package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Finds the elements of one change set resolution which go away, also inside of fragments: the ones whose mark says so,
 * the messages and destroys which can't stay without their lifeline, the fragments which span only lifelines which go,
 * and everything inside of a fragment or operand which goes. A fragment whose operands all go goes with them: it can't
 * stay without an operand.
 */
final class SequenceVanishingElements_V001 {
    private final String changeSet;
    private final ChangeResolution_V001 resolution;
    private final Set<String> vanishingLifelineIds;
    private final Set<AbstractElementModel_V001> vanishing = Collections.newSetFromMap(new IdentityHashMap<>());

    SequenceVanishingElements_V001(String changeSet, ChangeResolution_V001 resolution, Set<String> vanishingLifelineIds) {
        this.changeSet = changeSet;
        this.resolution = resolution;
        this.vanishingLifelineIds = vanishingLifelineIds;
    }

    /** @param topLevel the elements of the diagram, which hold the others
     * @return the elements which go, compared by identity */
    Set<AbstractElementModel_V001> in(List<? extends AbstractElementModel_V001> topLevel) {
        collect(topLevel, false);
        return vanishing;
    }

    private void collect(List<? extends AbstractElementModel_V001> level, boolean parentGoes) {
        for (AbstractElementModel_V001 element : level) {
            boolean goes = parentGoes || resolution.removesElement(element.change, changeSet) || hangsOnLifeline(element)
                || element instanceof FragmentModel_V001 fragment && fragment.spansOnly(vanishingLifelineIds);
            if (goes) {
                vanishing.add(element);
            }
            if (element instanceof FragmentModel_V001 fragment) {
                collectOperands(fragment, goes);
            }
        }
    }

    private void collectOperands(FragmentModel_V001 fragment, boolean fragmentGoes) {
        collect(fragment.operands, fragmentGoes);
        for (OperandModel_V001 operand : fragment.operands) {
            collect(operand.events, vanishing.contains(operand));
        }
        if (vanishing.containsAll(fragment.operands)) {
            vanishing.add(fragment);
        }
    }

    /** A message or a destroy can't stay without its lifeline. */
    private boolean hangsOnLifeline(AbstractElementModel_V001 element) {
        return element instanceof MessageModel_V001 message
            && vanishingLifelineIds.stream().anyMatch(message::endsAt)
            || element instanceof DestroyModel_V001 destroy && vanishingLifelineIds.contains(destroy.lifelineId);
    }
}

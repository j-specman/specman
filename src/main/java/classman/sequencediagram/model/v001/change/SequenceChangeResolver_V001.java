package classman.sequencediagram.model.v001.change;

import classman.classdiagram.model.v001.ChangeModel_V001;
import classman.classdiagram.model.v001.change.ChangeResolution_V001;
import classman.classdiagram.model.v001.change.TextSlotResolver_V001;
import classman.sequencediagram.model.v001.AbstractSequenceElementModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.HashSet;
import java.util.Set;

/**
 * Accepts or rejects the change marks of one change set in a whole sequence diagram, see change(...) and was(...) in the
 * grammar. The model is changed in place. Marks of other change sets stay as they are.
 * <p>
 * A message goes along with a lifeline which goes: a message can't stay without the lifeline it starts or ends at.
 */
public class SequenceChangeResolver_V001 {

    /** Added things stay, removed things go, changed texts keep their new text. */
    public void accept(SequenceDiagramModel_V001 model, String changeSet) {
        resolve(model, changeSet, ChangeResolution_V001.ACCEPT);
    }

    /** Added things go, removed things stay, changed texts get their backup back. */
    public void reject(SequenceDiagramModel_V001 model, String changeSet) {
        resolve(model, changeSet, ChangeResolution_V001.REJECT);
    }

    private void resolve(SequenceDiagramModel_V001 model, String changeSet, ChangeResolution_V001 resolution) {
        removeVanishing(model, changeSet, resolution);
        for (AbstractSequenceElementModel_V001 element : model.elements) {
            if (isMine(element.change, changeSet)) {
                element.change = null;
            }
        }
        new TextSlotResolver_V001(changeSet, resolution).resolve(SequenceTextSlots_V001.of(model));
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (lifeline.type == null) {
                lifeline.typeId = null;
            }
        }
    }

    /** Removes the elements which go away, the survivors keep their order. */
    private void removeVanishing(SequenceDiagramModel_V001 model, String changeSet, ChangeResolution_V001 resolution) {
        Set<String> vanishingLifelineIds = new HashSet<>();
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (vanishes(lifeline.change, changeSet, resolution) && lifeline.id != null) {
                vanishingLifelineIds.add(lifeline.id);
            }
        }
        model.elements.removeIf(element -> vanishes(element.change, changeSet, resolution)
            || element instanceof MessageModel_V001 message && endsAtOneOf(message, vanishingLifelineIds));
    }

    private boolean endsAtOneOf(MessageModel_V001 message, Set<String> lifelineIds) {
        return lifelineIds.stream().anyMatch(message::endsAt);
    }

    private boolean vanishes(ChangeModel_V001 change, String changeSet, ChangeResolution_V001 resolution) {
        return isMine(change, changeSet) && resolution.removesElementWith(change.type);
    }

    private boolean isMine(ChangeModel_V001 change, String changeSet) {
        return change != null && change.changeSet.equals(changeSet);
    }
}

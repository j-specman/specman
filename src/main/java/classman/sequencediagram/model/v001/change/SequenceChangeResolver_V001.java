package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.AnchorLineModel_V001;
import classman.common.model.v001.ChangeModel_V001;
import classman.common.model.v001.change.ChangeResolution_V001;
import classman.common.model.v001.change.TextSlotResolver_V001;
import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.TaggedValueModel_V001;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.HashSet;
import java.util.Set;

/**
 * Accepts or rejects the change marks of one change set in a whole sequence diagram, see change(...) and was(...) in the
 * grammar. The model is changed in place. Marks of other change sets stay as they are.
 * <p>
 * A message or a destroy goes along with a lifeline which goes: it can't stay without the lifeline it starts or ends at. An
 * activation goes along with its lifeline and with each of the two messages which start and end it. An
 * anchor line goes along with a note, lifeline or message which goes, for the same reason. A message end which named an
 * activation that goes hangs at the derived bar again.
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
        for (AbstractElementModel_V001 element : model.elements) {
            if (isMine(element.change, changeSet)) {
                element.change = null;
            }
        }
        resolveStereotypeMarks(model, changeSet, resolution);
        resolveTaggedValueMarks(model, changeSet, resolution);
        new TextSlotResolver_V001(changeSet, resolution).resolve(SequenceTextSlots_V001.of(model));
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (lifeline.stereotype == null) {
                SequenceTextSlots_V001.stereotypeSlotOf(lifeline).clear();
            }
            if (lifeline.type == null) {
                lifeline.typeId = null;
            }
        }
    }

    /** A stereotype which goes away leaves with everything which belongs to it, one which stays loses its mark. */
    private void resolveStereotypeMarks(SequenceDiagramModel_V001 model, String changeSet,
                                        ChangeResolution_V001 resolution) {
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (resolution.removesElement(lifeline.stereotypeElementChange, changeSet)) {
                SequenceTextSlots_V001.stereotypeSlotOf(lifeline).clear();
            }
            else if (isMine(lifeline.stereotypeElementChange, changeSet)) {
                lifeline.stereotypeElementChange = null;
            }
        }
    }

    /** A tagged value which goes away is taken out of the list, one which stays loses its mark. */
    private void resolveTaggedValueMarks(SequenceDiagramModel_V001 model, String changeSet,
                                         ChangeResolution_V001 resolution) {
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            lifeline.taggedValues.removeIf(tag -> resolution.removesElement(tag.change, changeSet));
            for (TaggedValueModel_V001 tag : lifeline.taggedValues) {
                if (isMine(tag.change, changeSet)) {
                    tag.change = null;
                }
            }
        }
    }

    /** Removes the elements which go away, the survivors keep their order. */
    private void removeVanishing(SequenceDiagramModel_V001 model, String changeSet, ChangeResolution_V001 resolution) {
        Set<String> vanishingLifelineIds = new HashSet<>();
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (resolution.removesElement(lifeline.change, changeSet) && lifeline.id != null) {
                vanishingLifelineIds.add(lifeline.id);
            }
        }
        Set<String> vanishingIds = new HashSet<>();
        for (AbstractElementModel_V001 element : model.elements) {
            if (element.id != null && !(element instanceof AnchorLineModel_V001)
                && (resolution.removesElement(element.change, changeSet)
                    || hangsOnOneOf(element, vanishingLifelineIds))) {
                vanishingIds.add(element.id);
            }
        }
        model.elements.removeIf(element -> resolution.removesElement(element.change, changeSet)
            || hangsOnOneOf(element, vanishingLifelineIds)
            || element instanceof ActivationModel_V001 activation && activation.refersToOneOf(vanishingIds)
            || element instanceof AnchorLineModel_V001 line && line.refersToOneOf(vanishingIds));
        model.forgetMissingActivations();
    }

    /** A message or a destroy can't stay without its lifeline. */
    private boolean hangsOnOneOf(AbstractElementModel_V001 element, Set<String> lifelineIds) {
        return element instanceof MessageModel_V001 message && endsAtOneOf(message, lifelineIds)
            || element instanceof DestroyModel_V001 destroy && lifelineIds.contains(destroy.lifelineId);
    }

    private boolean endsAtOneOf(MessageModel_V001 message, Set<String> lifelineIds) {
        return lifelineIds.stream().anyMatch(message::endsAt);
    }

    private boolean isMine(ChangeModel_V001 change, String changeSet) {
        return change != null && change.changeSet.equals(changeSet);
    }
}

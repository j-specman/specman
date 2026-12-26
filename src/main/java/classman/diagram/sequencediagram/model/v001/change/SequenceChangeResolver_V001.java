package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.common.model.v001.change.TextSlotResolver_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Accepts or rejects the change marks of one change set in a whole sequence diagram, see change(...) and was(...) in the
 * grammar. The model is changed in place. Marks of other change sets stay as they are.
 * <p>
 * A message or a destroy goes along with a lifeline which goes: it can't stay without the lifeline it starts or ends at. An
 * activation goes along with its lifeline and with the message which starts it; one whose end message goes stays and ends
 * at the last message which still hangs at it (at least at the one which starts it). An
 * anchor line goes along with a note, lifeline or message which goes, for the same reason. A message end which named an
 * activation that goes hangs at the derived bar again.
 * <p>
 * Inside of fragments the same holds: a fragment or operand which goes takes everything inside of it along, a fragment
 * whose operands all go goes, a lifeline which goes leaves the covers of the fragments, and a guard is a text like a
 * message text.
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
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (isMine(element.change, changeSet)) {
                element.change = null;
            }
        }
        resolveStereotypeMarks(model, changeSet, resolution);
        resolveTaggedValueMarks(model, changeSet, resolution);
        new TextSlotResolver_V001(changeSet, resolution).resolve(SequenceTextSlots_V001.of(model));
        for (StereotypeSlot_V001 stereotype : stereotypeSlots(model)) {
            if (stereotype.text() == null) {
                stereotype.clear();
            }
        }
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            if (lifeline.type == null) {
                lifeline.typeId = null;
            }
        }
    }

    /** A stereotype which goes away leaves with everything which belongs to it, one which stays loses its mark. */
    private void resolveStereotypeMarks(SequenceDiagramModel_V001 model, String changeSet,
                                        ChangeResolution_V001 resolution) {
        for (StereotypeSlot_V001 stereotype : stereotypeSlots(model)) {
            if (resolution.removesElement(stereotype.elementChange(), changeSet)) {
                stereotype.clear();
            }
            else if (isMine(stereotype.elementChange(), changeSet)) {
                stereotype.setElementChange(null);
            }
        }
    }

    /** The stereotypes of the lifelines and of the fragments. */
    private List<StereotypeSlot_V001> stereotypeSlots(SequenceDiagramModel_V001 model) {
        List<StereotypeSlot_V001> slots = new ArrayList<>();
        model.lifelines().forEach(lifeline -> slots.add(SequenceTextSlots_V001.stereotypeSlotOf(lifeline)));
        model.fragments().forEach(fragment -> slots.add(SequenceTextSlots_V001.stereotypeSlotOf(fragment)));
        return slots;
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
        Set<AbstractElementModel_V001> vanishing = new SequenceVanishingElements_V001(changeSet, resolution,
            vanishingLifelineIds).in(model.elements);
        Set<String> vanishingIds = new HashSet<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (element.id != null && !(element instanceof AnchorLineModel_V001) && vanishing.contains(element)) {
                vanishingIds.add(element.id);
            }
        }
        retargetStartedBars(model, vanishing, vanishingIds);
        shortenEndedBars(model, vanishing, vanishingIds);
        Set<String> goneIds = withBarsWhichCannotStay(model, vanishing, vanishingIds);
        model.elements.removeIf(element -> vanishing.contains(element)
            || element instanceof ActivationModel_V001 activation && activation.cannotStayWithout(vanishingIds)
            || element instanceof AnchorLineModel_V001 line && line.refersToOneOf(goneIds));
        for (FragmentModel_V001 fragment : model.fragments()) {
            fragment.operands.removeIf(vanishing::contains);
            fragment.operands.forEach(operand -> operand.events.removeIf(vanishing::contains));
            fragment.coveredLifelineIds.removeIf(vanishingLifelineIds::contains);
        }
        model.forgetMissingActivations();
    }

    /** The IDs of the vanishing elements and of the bars which go with them (their lifeline or starting message goes),
     * which an anchor line can lead to. */
    private Set<String> withBarsWhichCannotStay(SequenceDiagramModel_V001 model,
                                                Set<AbstractElementModel_V001> vanishing, Set<String> vanishingIds) {
        Set<String> goneIds = new HashSet<>(vanishingIds);
        for (ActivationModel_V001 bar : model.activations()) {
            if (bar.id != null && !vanishing.contains(bar) && bar.cannotStayWithout(vanishingIds)) {
                goneIds.add(bar.id);
            }
        }
        return goneIds;
    }

    /** A bar which a message starts, and which isn't going itself, stays when that message goes and other messages are
     * linked with it: the topmost remaining one starts it now (rules 15 and 16 of the editor specification, the user
     * wants the same for both sides), so the bar is shortened to its height. Without one it goes with the message. */
    private void retargetStartedBars(SequenceDiagramModel_V001 model, Set<AbstractElementModel_V001> vanishing,
                                     Set<String> vanishingIds) {
        for (ActivationModel_V001 bar : model.activations()) {
            boolean isStartGoing = bar.fromId != null && vanishingIds.contains(bar.fromId);
            if (isStartGoing && !vanishing.contains(bar) && !vanishingIds.contains(bar.lifelineId)) {
                SequenceBarLinks_V001.linkedMessages(model, bar).stream()
                    .filter(message -> !vanishing.contains(message)).findFirst()
                    .ifPresent(message -> bar.fromId = message.id);
            }
        }
    }

    /** A bar whose end message goes, but which stays, ends at the last message which still hangs at it, at least at the
     * message which starts it, without an extension. */
    private void shortenEndedBars(SequenceDiagramModel_V001 model, Set<AbstractElementModel_V001> vanishing,
                                  Set<String> vanishingIds) {
        for (ActivationModel_V001 activation : model.activations()) {
            boolean isEndGoing = activation.toId != null && vanishingIds.contains(activation.toId);
            if (isEndGoing && !vanishing.contains(activation) && !activation.cannotStayWithout(vanishingIds)) {
                activation.toId = SequenceBarLinks_V001.lastMessageAt(activation, model.messages(), vanishing::contains);
                activation.extension = 0;
            }
        }
    }

    private boolean isMine(ChangeModel_V001 change, String changeSet) {
        return change != null && change.changeSet.equals(changeSet);
    }
}

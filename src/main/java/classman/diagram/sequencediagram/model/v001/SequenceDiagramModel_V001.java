package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Model of a sequence diagram as written in a sequencediagram source. The elements keep their source order. */
public class SequenceDiagramModel_V001 {
    /** The word which starts the source of a sequence diagram. */
    public static final String KEYWORD = "sequencediagram";

    /** Null for a diagram without a name. */
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** 8 hex characters without parentheses, null for a diagram without an ID. */
    public String id;
    /** What the editor remembers about the diagram, never null; the diagram has no settings if it is empty. */
    public DiagramSettingsModel_V001 settings = new DiagramSettingsModel_V001();
    /** The top level of the source in its order. A fragment holds the events inside of it itself; {@link #allElements}
     * walks through them. */
    public final List<AbstractElementModel_V001> elements = new ArrayList<>();

    public SequenceDiagramModel_V001(String name) {
        this.name = name;
    }

    public List<LifelineModel_V001> lifelines() {
        return elementsOfType(LifelineModel_V001.class);
    }

    /** The lifelines from left to right, as the layout places them without knowing the widths of the heads: a lifeline with a
     * position stands there, one without stands right of the one before it in the source. */
    public List<LifelineModel_V001> lifelinesLeftToRight() {
        List<LifelineModel_V001> lifelines = lifelines();
        List<Double> places = new ArrayList<>();
        double previous = 0;
        for (LifelineModel_V001 lifeline : lifelines) {
            previous = lifeline.x != null ? lifeline.x : previous + 1;
            places.add(previous);
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < lifelines.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble(places::get));
        List<LifelineModel_V001> ordered = new ArrayList<>();
        for (int index : order) {
            ordered.add(lifelines.get(index));
        }
        return ordered;
    }

    /** @return the lifeline with the ID, null if there is none */
    public LifelineModel_V001 lifelineWithId(String lifelineId) {
        for (LifelineModel_V001 lifeline : lifelines()) {
            if (lifelineId.equals(lifeline.id)) {
                return lifeline;
            }
        }
        return null;
    }

    /** The messages and returns in the order of the source, which is the order in time, also the ones inside of fragments. */
    public List<MessageModel_V001> messages() {
        return elementsOfType(MessageModel_V001.class);
    }

    /** The destroys in the order of the source; with the messages they make the time, see {@link #elements}. */
    public List<DestroyModel_V001> destroys() {
        return elementsOfType(DestroyModel_V001.class);
    }

    /** The fragments, an outer one before the ones inside of it. */
    public List<FragmentModel_V001> fragments() {
        return elementsOfType(FragmentModel_V001.class);
    }

    /** The operands of all fragments, an outer fragment's before the ones of the fragments inside of it. */
    public List<OperandModel_V001> operands() {
        return elementsOfType(OperandModel_V001.class);
    }

    /** The messages and destroys in the order of the time, which is the order of the source, depth first. */
    public List<EventModel_V001> timeline() {
        List<EventModel_V001> events = new ArrayList<>();
        for (AbstractElementModel_V001 element : allElements()) {
            if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
                events.add((EventModel_V001) element);
            }
        }
        return events;
    }

    /** The rows of the diagram in the order of the time: messages (a draft is no row yet), destroys and the tops of
     * fragments, the top of a fragment before what is inside of it. */
    public List<EventModel_V001> rows() {
        List<EventModel_V001> rows = new ArrayList<>();
        for (AbstractElementModel_V001 element : allElements()) {
            boolean isRow = element instanceof DestroyModel_V001 || element instanceof FragmentModel_V001
                || element instanceof MessageModel_V001 message && !message.isDraft;
            if (isRow) {
                rows.add((EventModel_V001) element);
            }
        }
        return rows;
    }

    /** The activations in the order of the source. They are no events of the time: they span rows. */
    public List<ActivationModel_V001> activations() {
        return elementsOfType(ActivationModel_V001.class);
    }

    /** Lets a message end which names an activation that the diagram doesn't have any more hang at the derived activation
     * again, which is what happens to the messages of an activation which goes. */
    public void forgetMissingActivations() {
        Set<String> activationIds = new HashSet<>();
        for (ActivationModel_V001 activation : activations()) {
            activationIds.add(activation.id);
        }
        for (MessageModel_V001 message : messages()) {
            if (message.fromActivationId != null && !activationIds.contains(message.fromActivationId)) {
                message.fromActivationId = null;
            }
            if (message.toActivationId != null && !activationIds.contains(message.toActivationId)) {
                message.toActivationId = null;
            }
        }
    }

    /** @return true if a delete targets the lifeline or a destroy names it: no later event may touch it */
    public boolean isEnded(String lifelineId) {
        if (lifelineId == null) {
            return false;
        }
        for (MessageModel_V001 message : messages()) {
            if (message.kind == MessageKind_V001.DELETE && lifelineId.equals(message.toId)) {
                return true;
            }
        }
        for (DestroyModel_V001 destroy : destroys()) {
            if (lifelineId.equals(destroy.lifelineId)) {
                return true;
            }
        }
        return false;
    }

    /** @return the destroy which ends the lifeline, null if a delete ends it or nothing does */
    public DestroyModel_V001 destroyOf(String lifelineId) {
        if (lifelineId == null) {
            return null;
        }
        for (DestroyModel_V001 destroy : destroys()) {
            if (lifelineId.equals(destroy.lifelineId)) {
                return destroy;
            }
        }
        return null;
    }

    /** @return true if a message starts or ends at the lifeline: a create must be the first message which touches its
     * lifeline, so a lifeline which a message touches can't be constructed any more */
    public boolean isTouched(String lifelineId) {
        if (lifelineId == null) {
            return false;
        }
        for (MessageModel_V001 message : messages()) {
            if (lifelineId.equals(message.fromId) || lifelineId.equals(message.toId)) {
                return true;
            }
        }
        return false;
    }

    /** The notes in the order of the source, which is the order of the stack of the notes without a place. */
    public List<SequenceNoteModel_V001> notes() {
        return elementsOfType(SequenceNoteModel_V001.class);
    }

    /** The anchor lines of the notes in the order of the source. */
    public List<AnchorLineModel_V001> anchorLines() {
        return elementsOfType(AnchorLineModel_V001.class);
    }

    /** The colored boxes in the order they are drawn, the last one on top. They lie below every other part. */
    public List<BoxModel_V001> freeBoxes() {
        return elementsOfType(BoxModel_V001.class);
    }

    /** The links to other places, in the order of the source. */
    public List<LinkModel_V001> links() {
        return elementsOfType(LinkModel_V001.class);
    }

    private <T extends AbstractElementModel_V001> List<T> elementsOfType(Class<T> type) {
        List<T> result = new ArrayList<>();
        for (AbstractElementModel_V001 element : allElements()) {
            if (type.isInstance(element)) {
                result.add(type.cast(element));
            }
        }
        return result;
    }

    /** Every element depth first: a fragment is followed by its operands, each followed by its events. */
    public List<AbstractElementModel_V001> allElements() {
        List<AbstractElementModel_V001> result = new ArrayList<>();
        collect(elements, result);
        return result;
    }

    private void collect(List<? extends AbstractElementModel_V001> level, List<AbstractElementModel_V001> result) {
        for (AbstractElementModel_V001 element : level) {
            result.add(element);
            if (element instanceof FragmentModel_V001 fragment) {
                for (OperandModel_V001 operand : fragment.operands) {
                    result.add(operand);
                    collect(operand.events, result);
                }
            }
        }
    }

    /** The IDs which are taken: the one of the diagram and the ones of all elements, also inside of fragments. */
    public Set<String> usedIds() {
        Set<String> used = new HashSet<>();
        if (id != null) {
            used.add(id);
        }
        for (AbstractElementModel_V001 element : allElements()) {
            if (element.id != null) {
                used.add(element.id);
            }
        }
        return used;
    }
}

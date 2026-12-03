package classman.sequencediagram.model.v001;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.AnchorLineModel_V001;
import classman.common.model.v001.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Model of a sequence diagram as written in a sequencediagram source. The elements keep their source order. */
public class SequenceDiagramModel_V001 {
    /** Null for a diagram without a name. */
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** 8 hex characters without parentheses, null for a diagram without an ID. */
    public String id;
    public final List<AbstractElementModel_V001> elements = new ArrayList<>();

    public SequenceDiagramModel_V001(String name) {
        this.name = name;
    }

    public List<LifelineModel_V001> lifelines() {
        return elementsOfType(LifelineModel_V001.class);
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

    /** The messages and returns in the order of the source, which is the order in time. */
    public List<MessageModel_V001> messages() {
        return elementsOfType(MessageModel_V001.class);
    }

    /** The destroys in the order of the source; with the messages they make the time, see {@link #elements}. */
    public List<DestroyModel_V001> destroys() {
        return elementsOfType(DestroyModel_V001.class);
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

    private <T extends AbstractElementModel_V001> List<T> elementsOfType(Class<T> type) {
        List<T> result = new ArrayList<>();
        for (AbstractElementModel_V001 element : elements) {
            if (type.isInstance(element)) {
                result.add(type.cast(element));
            }
        }
        return result;
    }
}

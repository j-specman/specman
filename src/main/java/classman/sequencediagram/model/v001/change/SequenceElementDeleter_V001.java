package classman.sequencediagram.model.v001.change;

import classman.classdiagram.model.v001.ChangeModel_V001;
import classman.classdiagram.model.v001.ChangeType_V001;
import classman.sequencediagram.model.v001.AbstractSequenceElementModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Deletes a lifeline or a message from a sequence diagram, together with what hangs on it: the messages which start or
 * end at a lifeline. The model is changed in place.
 * <p>
 * Without change tracking, everything which goes is removed. With it, it is like for steps in Specman: What a change
 * set has added is removed right away, whatever else goes is marked as removed by the change set, so that the
 * change can be rejected.
 * <p>
 * Like in {@link classman.classdiagram.model.v001.change.ElementDeleter_V001}, the removal is done by marking the element as removed
 * by a change set which can't be written in a source, and accepting that.
 */
public class SequenceElementDeleter_V001 {
    private static final String DELETING = " deleting";

    private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

    /** Removes the element and everything which hangs on it. */
    public void delete(SequenceDiagramModel_V001 model, AbstractSequenceElementModel_V001 element) {
        element.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        resolver.accept(model, DELETING);
    }

    /** Removes what a change set has added, and marks the rest as removed by the change set. What is marked as removed
     * already stays as it is. */
    public void delete(SequenceDiagramModel_V001 model, AbstractSequenceElementModel_V001 element, String changeSet) {
        List<AbstractSequenceElementModel_V001> toRemove = new ArrayList<>();
        for (AbstractSequenceElementModel_V001 going : goingWith(model, element)) {
            if (going.change == null) {
                going.change = new ChangeModel_V001(ChangeType_V001.REMOVED, changeSet);
            }
            else if (going.change.type == ChangeType_V001.ADDED) {
                toRemove.add(going);
            }
        }
        for (AbstractSequenceElementModel_V001 added : toRemove) {
            added.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        }
        if (!toRemove.isEmpty()) {
            resolver.accept(model, DELETING);
        }
    }

    /** The element and, for a lifeline, the messages which start or end at it. */
    private List<AbstractSequenceElementModel_V001> goingWith(SequenceDiagramModel_V001 model,
                                                              AbstractSequenceElementModel_V001 element) {
        List<AbstractSequenceElementModel_V001> going = new ArrayList<>();
        going.add(element);
        if (element instanceof LifelineModel_V001 lifeline && lifeline.id != null) {
            for (MessageModel_V001 message : model.messages()) {
                if (message.endsAt(lifeline.id)) {
                    going.add(message);
                }
            }
        }
        return going;
    }
}

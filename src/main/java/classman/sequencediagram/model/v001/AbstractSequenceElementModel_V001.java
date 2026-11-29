package classman.sequencediagram.model.v001;

import classman.classdiagram.model.v001.ChangeModel_V001;
import classman.classdiagram.model.v001.ChangeType_V001;

/** Base of everything which is drawn in a sequence diagram on its own: lifelines and messages. */
public abstract class AbstractSequenceElementModel_V001 {
    /** 8 lower-case hex characters like a Specman step ID, null if the source doesn't give one. */
    public String id;
    /** Null if no change set added or removed the element. */
    public ChangeModel_V001 change;

    /** @return true if a change set removed the element, which stays in the diagram until the change is accepted */
    public boolean isRemoved() {
        return change != null && change.type == ChangeType_V001.REMOVED;
    }
}

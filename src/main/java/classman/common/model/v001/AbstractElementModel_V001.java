package classman.common.model.v001;

/** Base of everything which is drawn in a diagram on its own: classes, relations and notes, lifelines and messages. */
public abstract class AbstractElementModel_V001 {
    /** 8 lower-case hex characters like a Specman step ID, null if the source doesn't give one. */
    public String id;
    /** Null if no change set added or removed the element. */
    public ChangeModel_V001 change;

    /** @return true if a change set removed the element, which stays in the diagram until the change is accepted */
    public boolean isRemoved() {
        return change != null && change.type == ChangeType_V001.REMOVED;
    }

    /** @return true if a change set added the element, which goes if the change is rejected */
    public boolean isAdded() {
        return change != null && change.type == ChangeType_V001.ADDED;
    }
}

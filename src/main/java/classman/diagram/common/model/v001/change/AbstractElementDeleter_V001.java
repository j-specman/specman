package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Deletes an element from a diagram, together with what hangs on it. The model is changed in place.
 * <p>
 * Without change tracking, everything which goes is removed. With it, it is like for steps in Specman: What a change
 * set has added is removed right away, whatever else goes is marked as removed by the change set, so that the
 * change can be rejected.
 * <p>
 * The removal is done by marking the element as removed by a change set which can't be written in a source, and
 * accepting that. The kind of diagram says how it accepts and what hangs on an element.
 */
public abstract class AbstractElementDeleter_V001<M, E extends AbstractElementModel_V001> {
    protected static final String DELETING = "\0deleting";

    /** Accepts the marks of the change set in the whole diagram. */
    protected abstract void accept(M model, String changeSet);

    /** The element and what goes with it. */
    protected abstract List<? extends AbstractElementModel_V001> goingWith(M model, E element);

    /** Removes the element and everything which hangs on it. */
    public void delete(M model, E element) {
        element.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        accept(model, DELETING);
    }

    /** Removes what the change set has added, and marks the rest as removed by it. What is marked as removed already
     * stays as it is. */
    public void delete(M model, E element, String changeSet) {
        markGoing(model, goingWith(model, element), changeSet);
    }

    /** What is marked as removed by the change set, or removed right away if a change set has added it. */
    protected void markGoing(M model, List<? extends AbstractElementModel_V001> going, String changeSet) {
        List<AbstractElementModel_V001> toRemove = new ArrayList<>();
        for (AbstractElementModel_V001 goingElement : going) {
            if (goingElement.change == null) {
                goingElement.change = new ChangeModel_V001(ChangeType_V001.REMOVED, changeSet);
            }
            else if (goingElement.isAdded()) {
                toRemove.add(goingElement);
            }
        }
        for (AbstractElementModel_V001 added : toRemove) {
            added.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        }
        if (!toRemove.isEmpty()) {
            accept(model, DELETING);
        }
    }
}

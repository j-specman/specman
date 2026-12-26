package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;

/**
 * Gives an element a stereotype, changes it or removes it. An element has at most one, which is a list entry like an
 * info of an attribute. With a change set, a new one is marked as added, a removed one is marked as removed and keeps
 * its text, a changed one gets a text mark with its old text. One which a change set has added is simply gone if it is
 * removed, and one which the change set has removed and which is typed again is not removed any more. This holds in an
 * element which a change set has added, too: what is added to it later is a change of its own.
 */
public class StereotypeChanger_V001 {

    /** @param newText without the angle brackets, empty to remove the stereotype
     * @param changeSet null if changes are not tracked */
    public void set(StereotypeSlot_V001 stereotype, String newText, String changeSet) {
        boolean markable = changeSet != null;
        if (newText.isEmpty()) {
            remove(stereotype, changeSet, markable);
        }
        else {
            put(stereotype, newText, changeSet, markable);
        }
    }

    private void remove(StereotypeSlot_V001 stereotype, String changeSet, boolean markable) {
        if (stereotype.text() == null || isMarked(stereotype, ChangeType_V001.REMOVED)) {
            return;
        }
        if (!markable || isMarked(stereotype, ChangeType_V001.ADDED)) {
            stereotype.clear();
        }
        else {
            stereotype.setElementChange(new ChangeModel_V001(ChangeType_V001.REMOVED, changeSet));
        }
    }

    private void put(StereotypeSlot_V001 stereotype, String newText, String changeSet, boolean markable) {
        if (stereotype.text() == null) {
            stereotype.setText(newText);
            if (markable) {
                stereotype.setElementChange(new ChangeModel_V001(ChangeType_V001.ADDED, changeSet));
            }
            return;
        }
        if (markable && isMarked(stereotype, ChangeType_V001.REMOVED)
            && stereotype.elementChange().changeSet.equals(changeSet)) {
            stereotype.setElementChange(null);
        }
        TextTracking_V001.set(stereotype.textSlot(), newText, changeSet,
            markable && stereotype.elementChange() == null);
    }

    private static boolean isMarked(StereotypeSlot_V001 stereotype, ChangeType_V001 type) {
        return stereotype.elementChange() != null && stereotype.elementChange().type == type;
    }
}

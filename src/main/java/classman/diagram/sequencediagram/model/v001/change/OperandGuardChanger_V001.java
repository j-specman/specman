package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

/**
 * Gives the guard of an operand a new text. While changes are tracked, the guard gets the mark was(changeSet, "old text")
 * of the change set, so that the change can be accepted or rejected, like the text of a message. The text is optional:
 * the empty text removes the guard, and a removed one stays as the empty text with the mark. The mark inside of an
 * operand or a fragment which a change set has added or removed is ignored in the display, so the guard of such an
 * operand is changed without a mark.
 */
public class OperandGuardChanger_V001 {

    /** Gives the operand the guard without tracking. The empty text removes the guard. */
    public void setGuard(OperandModel_V001 operand, String newGuard) {
        TextTracking_V001.set(guardOf(operand), newGuard, null, false);
    }

    /** Gives the operand the guard as a change of the change set.
     * @param isInChangedFragment true if the fragment of the operand is added or removed by a change set */
    public void setGuard(OperandModel_V001 operand, String newGuard, String changeSet, boolean isInChangedFragment) {
        TextTracking_V001.set(guardOf(operand), newGuard, changeSet, operand.change == null && !isInChangedFragment);
    }

    private static TextSlot_V001 guardOf(OperandModel_V001 operand) {
        return TextSlot_V001.optional(() -> operand.guard, text -> operand.guard = text,
            () -> operand.guardChange, mark -> operand.guardChange = mark);
    }
}

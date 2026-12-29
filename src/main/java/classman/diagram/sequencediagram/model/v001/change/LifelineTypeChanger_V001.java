package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

/**
 * Gives a lifeline another type, or takes it away with the empty text. While changes are tracked, the type gets the
 * mark was(changeSet, "old type") of the change set, so that the change can be accepted or rejected, see
 * {@link TextTracking_V001}. A removed type stays as the empty text with its mark. The mark inside a lifeline which a
 * change set has added is not set, the lifeline is new as a whole. The reference to a class of a class model goes with
 * the old text, it doesn't fit the new one.
 */
public class LifelineTypeChanger_V001 {

    /** Gives the lifeline the type without tracking. */
    public void setType(LifelineModel_V001 lifeline, String newType) {
        TextTracking_V001.set(SequenceTextSlots_V001.typeOf(lifeline), newType, null, false);
        lifeline.typeId = null;
    }

    /** Gives the lifeline the name of a class of a class model as its type, without tracking: the lifeline refers to
     * the class by its ID. */
    public void setTypeFromClass(LifelineModel_V001 lifeline, String className, String classId) {
        TextTracking_V001.set(SequenceTextSlots_V001.typeOf(lifeline), className, null, false);
        lifeline.typeId = classId;
    }

    /** Gives the lifeline the type as a change of the change set. */
    public void setType(LifelineModel_V001 lifeline, String newType, String changeSet) {
        TextTracking_V001.set(SequenceTextSlots_V001.typeOf(lifeline), newType, changeSet, lifeline.change == null);
        lifeline.typeId = null;
    }
}

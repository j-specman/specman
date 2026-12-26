package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextTracking_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

/**
 * Gives a lifeline a new name. While changes are tracked, the name gets the mark was(changeSet, "old name") of the change
 * set, so that the change can be accepted or rejected, see {@link TextTracking_V001}. The mark inside a lifeline which a
 * change set has added is not set, the lifeline is new as a whole. The name is mandatory: it can be changed, but not
 * taken away.
 */
public class LifelineNameChanger_V001 {

    /** Gives the lifeline the name without tracking. */
    public void setName(LifelineModel_V001 lifeline, String newName) {
        TextTracking_V001.set(SequenceTextSlots_V001.nameOf(lifeline), newName, null, false);
    }

    /** Gives the lifeline the name as a change of the change set. */
    public void setName(LifelineModel_V001 lifeline, String newName, String changeSet) {
        TextTracking_V001.set(SequenceTextSlots_V001.nameOf(lifeline), newName, changeSet, lifeline.change == null);
    }
}

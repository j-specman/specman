package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.change.StereotypeChanger_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;

/**
 * Gives a lifeline a new stereotype, see {@link StereotypeChanger_V001} for what a change set makes of it. The marks
 * inside a lifeline which a change set has added or removed are ignored in the display, but a stereotype which is put
 * into such a lifeline is a change of its own, like in a class.
 */
public class LifelineTextChanger_V001 {
    private final StereotypeChanger_V001 stereotypes = new StereotypeChanger_V001();

    /** Gives the lifeline the stereotype, written without the angle brackets, without tracking. The empty text removes
     * the stereotype. */
    public void setStereotype(LifelineModel_V001 lifeline, String newStereotype) {
        stereotypes.set(SequenceTextSlots_V001.stereotypeSlotOf(lifeline), newStereotype, null);
    }

    /** Gives the lifeline the stereotype, written without the angle brackets, as a change of the change set: it is
     * added, removed (the empty text) or its text is changed. */
    public void setStereotype(LifelineModel_V001 lifeline, String newStereotype, String changeSet) {
        stereotypes.set(SequenceTextSlots_V001.stereotypeSlotOf(lifeline), newStereotype, changeSet);
    }
}

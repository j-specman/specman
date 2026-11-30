package classman.sequencediagram.model.v001;

import classman.common.model.v001.AbstractElementModel_V001;

/** Model of the destruction of a lifeline which no message causes: a row of the time with an X on the lifeline. */
public class DestroyModel_V001 extends AbstractElementModel_V001 {
    /** The ID of the lifeline which ends here. */
    public String lifelineId;

    public DestroyModel_V001(String lifelineId) {
        this.lifelineId = lifelineId;
    }
}

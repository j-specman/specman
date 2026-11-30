package classman.sequencediagram.model.v001;

import classman.common.model.v001.AbstractElementModel_V001;

/** Model of an activation, the bar on a lifeline which shows that the lifeline is busy processing: from the message
 * which starts it (usually the call) to the message which ends it (usually the return). The bar is no event of the
 * time, it spans rows. */
public class ActivationModel_V001 extends AbstractElementModel_V001 {
    /** The ID of the lifeline which is busy. */
    public String lifelineId;
    /** The ID of the message which starts the bar. Both messages need an ID. */
    public String fromId;
    /** The ID of the message which ends the bar, null if it runs to the end of the lifeline. */
    public String toId;

    public ActivationModel_V001(String lifelineId, String fromId, String toId) {
        this.lifelineId = lifelineId;
        this.fromId = fromId;
        this.toId = toId;
    }
}

package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.Collection;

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
    /** How many units the bar reaches further down than the message which ends it needs, 0 if it ends as the
     * layout lets it. Only has a meaning if there is an end message. */
    public int extension;

    public ActivationModel_V001(String lifelineId, String fromId, String toId) {
        this.lifelineId = lifelineId;
        this.fromId = fromId;
        this.toId = toId;
    }

    /** @return true if the activation stands on a lifeline with one of the IDs, or is started by a message with one of
     * them: it can't stay without them. A bar whose end message goes stays and ends earlier. */
    public boolean cannotStayWithout(Collection<String> ids) {
        return ids.contains(lifelineId) || ids.contains(fromId);
    }
}

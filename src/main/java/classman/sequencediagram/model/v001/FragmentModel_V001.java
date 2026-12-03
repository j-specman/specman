package classman.sequencediagram.model.v001;

import java.util.ArrayList;
import java.util.List;

/**
 * Model of a combined fragment: a box around events of some lifelines, divided into operands. The box is derived from
 * the covered lifelines and the operands; only the covered lifelines, the top and the heights are stored. Its y is the
 * y of its top, as for a message.
 */
public class FragmentModel_V001 extends EventModel_V001 {
    public FragmentOperator_V001 operator;
    /** Shown with the operator, for loop the repeat counts. Null if there is none. */
    public String text;
    /** The IDs of the lifelines the box spans, in the order of the source. Empty if the source doesn't name them: the
     * layout derives them from the events inside. */
    public final List<String> coveredLifelineIds = new ArrayList<>();
    /** At least one, from top to bottom. */
    public final List<OperandModel_V001> operands = new ArrayList<>();

    public FragmentModel_V001(FragmentOperator_V001 operator) {
        this.operator = operator;
    }
}

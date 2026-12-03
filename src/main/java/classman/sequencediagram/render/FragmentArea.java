package classman.sequencediagram.render;

import classman.sequencediagram.model.v001.FragmentModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** Where a combined fragment is: its box, the pentagon with its operator, and its operands from top to bottom. */
public class FragmentArea {
    public final FragmentModel_V001 fragment;
    /** The whole box, which ends where its last operand ends. */
    public final Rectangle2D.Double box;
    /** The pentagon at the top left corner of the box which shows the operator and its text. */
    public final Rectangle2D.Double pentagon;
    /** How many fragments enclose this one, 0 for one at the top level. */
    public final int depth;
    public final List<OperandArea> operands;

    public FragmentArea(FragmentModel_V001 fragment, Rectangle2D.Double box, Rectangle2D.Double pentagon, int depth,
                        List<OperandArea> operands) {
        this.fragment = fragment;
        this.box = box;
        this.pentagon = pentagon;
        this.depth = depth;
        this.operands = List.copyOf(operands);
    }
}

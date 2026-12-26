package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** Where a combined fragment is: its box, the pentagon with its operator, and its operands from top to bottom. */
public class FragmentArea {
    /** How far the box reaches out beyond the lifelines and boxes which it encloses, and the least space between the side
     * of a box and the side of the one around it. */
    public static final double INSET = SequenceDiagramStyle.FRAGMENT_INSET;
    /** The least space between the top of a fragment and the arrow or the bar above it. */
    public static final double TOP_GAP = SequenceDiagramStyle.FRAGMENT_TOP_GAP;
    /** How far above the bottom of an operand what stands in it has to end, so that the operand doesn't grow. */
    public static final double BOTTOM_CLEARANCE =
        SequenceDiagramStyle.MESSAGE_GAP + SequenceDiagramStyle.OPERAND_BOTTOM_GAP;
    /** How far below its arrow the short bar of a message reaches, which nothing else may stand on. */
    public static final double BAR_REACH = SequenceDiagramStyle.MESSAGE_GAP;

    /** How far below its arrow a message holds a fragment which stands after it in the source: its short bar and the gap
     * which the layout keeps below a row. A message which goes past the top of a fragment by less than this still goes
     * before it, so that nothing sticks to the height of the other. */
    public static final double PASSING_MARGIN = BAR_REACH + TOP_GAP;

    public final FragmentModel_V001 fragment;
    /** The whole box, which ends where its last operand ends. */
    public final Rectangle2D.Double box;
    /** The pentagon at the top left corner of the box which shows the operator and its text. */
    public final Rectangle2D.Double pentagon;
    /** How many fragments enclose this one, 0 for one at the top level. */
    public final int depth;
    public final List<OperandArea> operands;
    /** Where the free text of the fragment stands in the pentagon, behind the operator; no width if there is none. */
    public final Rectangle2D.Double labelTextArea;
    /** The row of the stereotype with its angle brackets in the pentagon, null if the fragment shows none. */
    public final Rectangle2D.Double stereotypeRow;
    /** The text between the angle brackets of the stereotype row, which is where the user types it; null like the row. */
    public final Rectangle2D.Double stereotypeText;

    public FragmentArea(FragmentModel_V001 fragment, Rectangle2D.Double box, Rectangle2D.Double pentagon, int depth,
                        List<OperandArea> operands, Rectangle2D.Double labelTextArea,
                        Rectangle2D.Double stereotypeRow, Rectangle2D.Double stereotypeText) {
        this.fragment = fragment;
        this.box = box;
        this.pentagon = pentagon;
        this.depth = depth;
        this.operands = List.copyOf(operands);
        this.labelTextArea = labelTextArea;
        this.stereotypeRow = stereotypeRow;
        this.stereotypeText = stereotypeText;
    }

    /** @return true if what the frame takes up is beside the box, at least a gap away from its sides, so that it may stand
     * at the height of the box */
    public boolean isBeside(java.awt.geom.Rectangle2D frame) {
        return frame.getMaxX() < box.x - TOP_GAP || frame.getMinX() > box.getMaxX() + TOP_GAP;
    }
}

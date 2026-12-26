package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;

/** The sizes which a fragment can't be made smaller than, measured with the fonts of the diagram: what the editor needs to
 * know before there is a fragment to lay out. */
public final class FragmentSizes {
    private final FragmentLayouter layouter;

    FragmentSizes(FragmentLayouter layouter) {
        this.layouter = layouter;
    }

    /** @return the least height of an operand of a fragment with the operator: its header row and room for a bar, or the
     * header row only for an operator which may be flat */
    public double minOperandHeight(FragmentOperator_V001 operator) {
        return layouter.minOperandHeight(operator);
    }

    /** @return the height of the header row of an operand, where the pentagon stands */
    public double headerRowHeight() {
        return layouter.headerRowHeight();
    }

    /** @return the width of the pentagon with the operator, which the box is at least as wide as */
    public double pentagonWidth(FragmentOperator_V001 operator) {
        return layouter.pentagonWidth(new FragmentModel_V001(operator));
    }
}

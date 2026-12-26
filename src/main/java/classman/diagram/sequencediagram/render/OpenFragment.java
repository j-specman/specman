package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.BoxGeometry;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A fragment which the layout has opened and not closed yet: what it knows about its rows and what it encloses. */
final class OpenFragment {
    final FragmentModel_V001 fragment;
    /** How many fragments enclose it. */
    final int depth;
    final double top;
    /** The place of its area in the list of all areas, which is in the order of opening. */
    final int slot;
    final List<Double> operandTops = new ArrayList<>();
    final List<Double> operandBottoms = new ArrayList<>();
    /** What the events inside and the boxes of the fragments inside took, null as long as there is nothing. */
    private Rectangle2D.Double bounds;
    /** The y of the lowest row in the operand which is open now: where the last message of it arrives, or the bottom of
     * a fragment in it; negative infinity as long as it has none. */
    private double lowestRow = Double.NEGATIVE_INFINITY;

    OpenFragment(FragmentModel_V001 fragment, int depth, double top, int slot) {
        this.fragment = fragment;
        this.depth = depth;
        this.top = top;
        this.slot = slot;
    }

    void contain(Rectangle2D.Double added) {
        bounds = BoxGeometry.union(bounds, added);
    }

    /** Notes a row which stands in the operand which is open now. */
    void noteRow(double y) {
        lowestRow = Math.max(lowestRow, y);
    }

    /** @return the y of the lowest row in the operand which is open now, negative infinity if it has none */
    double lowestRow() {
        return lowestRow;
    }

    /** Starts to look at the rows of the next operand. */
    void startOperand() {
        lowestRow = Double.NEGATIVE_INFINITY;
    }

    /** @return what the box has to enclose besides the lifelines it covers, null if there is nothing */
    Rectangle2D.Double contained() {
        return bounds;
    }
}

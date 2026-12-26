package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.FontLayouters;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.FRAGMENT_INSET;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.MESSAGE_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.OPERAND_BOTTOM_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ROW_CLEARANCE;

/**
 * The rows of the fragments while the layout walks the time line. It is told where a fragment and its operands open and
 * close and hands back where the next row starts: an operand starts with a header row for its guard, ends below its
 * last event, and the next operand starts there. The box of a fragment is known when it closes, because it has to
 * enclose what is inside.
 */
final class FragmentRows {
    private final FontLayouters<FragmentLayouter> layouters;
    private final Map<String, Double> centers;
    private final Deque<OpenFragment> open = new ArrayDeque<>();
    private final List<FragmentArea> areas = new ArrayList<>();
    private Rectangle2D.Double covered;

    /** @param centers the x of the middle of each lifeline by its ID */
    FragmentRows(FontLayouters<FragmentLayouter> layouters, Map<String, Double> centers) {
        this.layouters = layouters;
        this.centers = centers;
    }

    /** Opens a fragment. Its top is the row it would start at, or the y it asks for if that is lower, rounded up to a whole
     * number like the rows, so that a y can pin it: the order of the time
     * is never changed by a y.
     * @return the y where its first operand starts */
    double open(FragmentModel_V001 fragment, double top) {
        double fragmentTop = Math.ceil(fragment.y == null ? top : Math.max(top, fragment.y));
        open.push(new OpenFragment(fragment, open.size(), fragmentTop, areas.size()));
        areas.add(null);
        return fragmentTop;
    }

    /** @return the y where the events of the operand start, below its header row */
    double openOperand(double top) {
        open.peek().operandTops.add(top);
        open.peek().startOperand();
        return top + layoutOf(open.peek().fragment).headerRowHeight();
    }

    /** Tells the innermost open fragment that something it has to enclose was laid out there. */
    void contain(Rectangle2D.Double bounds) {
        if (!open.isEmpty()) {
            open.peek().contain(bounds);
        }
    }

    /** Tells the operand which is open that a row of it arrives at the y, so that the operand ends below its own rows and
     * not below rows of other lifelines which stand lower beside the fragment. */
    void noteRow(double y) {
        if (!open.isEmpty()) {
            open.peek().noteRow(y);
        }
    }

    /** @param top the row after the last event of the operand, or the first row of an operand without events: the row
     * after the last event is where a short bar of its message ends, so the operand ends a little below it. An empty
     * operand of a fragment which may be flat ends at its header row. For an operand with rows the rows which were noted
     * count, not the top, which flows below everything laid out before.
     * @return where the operand ends, which is where the next one starts */
    double closeOperand(OperandModel_V001 operand, double top) {
        OpenFragment frame = open.peek();
        double operandTop = frame.operandTops.get(frame.operandTops.size() - 1);
        boolean isFlat = frame.fragment.operator.mayBeFlat() && operand.events.isEmpty();
        double rowsTop = frame.lowestRow() == Double.NEGATIVE_INFINITY ? top : frame.lowestRow() + MESSAGE_GAP;
        double bottom = Math.max(rowsTop + (isFlat ? 0 : OPERAND_BOTTOM_GAP),
            operandTop + layoutOf(frame.fragment).minOperandHeight(frame.fragment.operator));
        if (operand.height != null) {
            bottom = Math.max(bottom, operandTop + operand.height);
        }
        frame.operandBottoms.add(bottom);
        return bottom;
    }

    /** @return where the box ends, which is where its last operand ends
     * @throws IllegalArgumentException if the fragment covers a lifeline which the diagram doesn't have, or spans none */
    double closeFragment() {
        OpenFragment frame = open.pop();
        double bottom = frame.operandBottoms.get(frame.operandBottoms.size() - 1);
        Rectangle2D.Double box = boxOf(frame, bottom);
        areas.set(frame.slot, layoutOf(frame.fragment).area(frame.fragment, frame.depth, box, frame.operandTops, frame.operandBottoms));
        covered = BoxGeometry.union(covered, box);
        contain(box);
        noteRow(bottom);
        return bottom;
    }

    /** @return the y where the content of the operand which is open now starts, the given one if no fragment is open: the
     * floor of what stands in it */
    double contentTopOfOpenOperand(double outsideOfFragments) {
        if (open.isEmpty() || open.peek().operandTops.isEmpty()) {
            return outsideOfFragments;
        }
        OpenFragment frame = open.peek();
        return frame.operandTops.get(frame.operandTops.size() - 1) + layoutOf(frame.fragment).headerRowHeight();
    }

    /** @return the y below which a message must stand which reaches from the left to the right x: a little below the bottom
     * of the lowest closed fragment whose box it reaches under, negative infinity if it reaches under none */
    double floorBelowClosedOverlapping(double left, double right) {
        double floor = Double.NEGATIVE_INFINITY;
        for (FragmentArea area : areas) {
            if (area != null && area.box.getMaxX() >= left && area.box.x <= right) {
                floor = Math.max(floor, area.box.getMaxY() + ROW_CLEARANCE);
            }
        }
        return floor;
    }

    /** @return the y of the bottom of the lowest closed fragment whose box is not beside the stretch from the left to the
     * right x (by at least a gap), negative infinity if there is none: fragments which share no lifeline with it may stand
     * at its height */
    double lowestClosedBottomOverlapping(double left, double right) {
        double lowest = Double.NEGATIVE_INFINITY;
        for (FragmentArea area : areas) {
            if (area != null && !isBeside(area, left, right)) {
                lowest = Math.max(lowest, area.box.getMaxY());
            }
        }
        return lowest;
    }

    private static boolean isBeside(FragmentArea area, double left, double right) {
        return area.box.getMaxX() + FragmentArea.TOP_GAP < left || area.box.x - FragmentArea.TOP_GAP > right;
    }

    /** @return from where to where the box of the fragment reaches at least, known when it opens: the covered
     * lifelines and the inset beyond them, without what the content widens it by */
    double[] leastSpanOf(FragmentModel_V001 fragment) {
        double left = Double.POSITIVE_INFINITY;
        double right = Double.NEGATIVE_INFINITY;
        for (String lifelineId : coveredIds(fragment)) {
            left = Math.min(left, centerOf(lifelineId));
            right = Math.max(right, centerOf(lifelineId));
        }
        return new double[] {left - FRAGMENT_INSET, right + FRAGMENT_INSET};
    }

    /** @return the areas of the closed fragments, an outer one before the ones inside of it */
    List<FragmentArea> areas() {
        return areas;
    }

    /** @return what all boxes together cover, null if there is no fragment */
    Rectangle2D.Double covered() {
        return covered;
    }

    /** The box reaches from the leftmost to the rightmost covered lifeline, further where the events inside or the boxes
     * of the fragments inside reach out, and the inset beyond that on each side. The user may push a side further out, up
     * to an inset before the next lifeline which isn't covered, but never in. */
    private Rectangle2D.Double boxOf(OpenFragment frame, double bottom) {
        double leftCenter = Double.POSITIVE_INFINITY;
        double rightCenter = Double.NEGATIVE_INFINITY;
        for (String lifelineId : coveredIds(frame.fragment)) {
            double center = centerOf(lifelineId);
            leftCenter = Math.min(leftCenter, center);
            rightCenter = Math.max(rightCenter, center);
        }
        double left = leftCenter;
        double right = rightCenter;
        Rectangle2D.Double contained = frame.contained();
        if (contained != null) {
            left = Math.min(left, contained.getMinX());
            right = Math.max(right, contained.getMaxX());
        }
        if (left > right) {
            throw new IllegalArgumentException("A fragment covers no lifeline and has nothing inside which tells where it"
                + " stands: the diagram has no lifeline at all");
        }
        double width = Math.max(right - left + 2 * FRAGMENT_INSET, layoutOf(frame.fragment).pentagonWidth(frame.fragment));
        double boxLeft = pushedLeft(frame.fragment, leftCenter, left - FRAGMENT_INSET);
        double boxRight = pushedRight(frame.fragment, rightCenter, left - FRAGMENT_INSET + width);
        return new Rectangle2D.Double(boxLeft, frame.top, boxRight - boxLeft, bottom - frame.top);
    }

    /** @param computed the left side without the wish of the user, which is as far in as the side may go */
    private double pushedLeft(FragmentModel_V001 fragment, double leftCenter, double computed) {
        if (fragment.leftReach == null) {
            return computed;
        }
        double wanted = leftCenter - fragment.leftReach;
        double nextCenter = centers.values().stream().filter(center -> center < leftCenter)
            .mapToDouble(Double::doubleValue).max().orElse(Double.NEGATIVE_INFINITY);
        return Math.min(computed, Math.max(wanted, nextCenter + FRAGMENT_INSET));
    }

    /** @param computed the right side without the wish of the user, which is as far in as the side may go */
    private double pushedRight(FragmentModel_V001 fragment, double rightCenter, double computed) {
        if (fragment.rightReach == null) {
            return computed;
        }
        double wanted = rightCenter + fragment.rightReach;
        double nextCenter = centers.values().stream().filter(center -> center > rightCenter)
            .mapToDouble(Double::doubleValue).min().orElse(Double.POSITIVE_INFINITY);
        return Math.max(computed, Math.min(wanted, nextCenter - FRAGMENT_INSET));
    }

    /** The lifelines it names, else the ones its events touch, else all of them. */
    private Collection<String> coveredIds(FragmentModel_V001 fragment) {
        if (!fragment.coveredLifelineIds.isEmpty()) {
            return fragment.coveredLifelineIds;
        }
        Collection<String> inside = fragment.lifelineIdsInside();
        return inside.isEmpty() ? centers.keySet() : inside;
    }

    private FragmentLayouter layoutOf(FragmentModel_V001 fragment) {
        return layouters.of(fragment.style);
    }

    private double centerOf(String lifelineId) {
        Double center = centers.get(lifelineId);
        if (center == null) {
            throw new IllegalArgumentException("The diagram has no lifeline with the ID " + lifelineId
                + ", a fragment refers to it");
        }
        return center;
    }
}

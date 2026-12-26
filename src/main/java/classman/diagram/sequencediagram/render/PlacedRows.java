package classman.diagram.sequencediagram.render;

import java.util.ArrayList;
import java.util.List;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ROW_CLEARANCE;

/** The rows which are laid out so far, to tell how high a message which the user has put at a y may stand: its text must
 * stay clear of the arrow of a row whose arrow or text is over the same stretch of the diagram. A row over another stretch
 * is no obstacle, also if it touches the same lifeline from the other side: the messages between the Portal and the
 * Backend don't make room for one between the Employee and the Portal. The time never goes up: a message stands at least
 * as low as the row before it. */
final class PlacedRows {
    private final List<PlacedRow> rows = new ArrayList<>();

    /** Remembers a row which was laid out.
     * @param left the left end of its arrow and text
     * @param right the right end of its arrow and text
     * @param arrivalY the y of its lowest arrow */
    void add(double left, double right, double arrivalY) {
        rows.add(new PlacedRow(left, right, arrivalY));
    }

    /** @return the lowest y which a row over the stretch has to stand below, the arrival of each row which could touch
     * the stretch plus the clearance; negative infinity if there is none */
    double floorBelow(double left, double right, double clearance) {
        double floor = Double.NEGATIVE_INFINITY;
        for (PlacedRow row : rows) {
            if (row.isObstacleFor(left, right)) {
                floor = Math.max(floor, row.arrivalY + clearance);
            }
        }
        return floor;
    }

    /** @param left the left end of the arrow and text of the message
     * @param right the right end of its arrow and text
     * @param textToArrow the distance from the top of its text to its arrow
     * @param previousArrowY the y of the arrow of the row before it
     * @return the y of the highest arrow which the message may have */
    double highestArrow(double left, double right, double textToArrow, double previousArrowY) {
        double highest = previousArrowY;
        for (PlacedRow row : rows) {
            if (row.isObstacleFor(left, right)) {
                highest = Math.max(highest, row.arrivalY + ROW_CLEARANCE + textToArrow);
            }
        }
        return highest;
    }
}

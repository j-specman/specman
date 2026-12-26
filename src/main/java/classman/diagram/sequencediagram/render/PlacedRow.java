package classman.diagram.sequencediagram.render;

/** One row which was laid out: the stretch of the diagram its arrow and text cover, and the y of its lowest arrow. */
final class PlacedRow {
    private final double left;
    private final double right;
    final double arrivalY;

    PlacedRow(double left, double right, double arrivalY) {
        this.left = left;
        this.right = right;
        this.arrivalY = arrivalY;
    }

    /** @return true if an arrow or text over that stretch could touch the row: the stretches overlap, which two stretches
     * which only meet at a lifeline don't */
    boolean isObstacleFor(double otherLeft, double otherRight) {
        return otherRight > left && right > otherLeft;
    }
}

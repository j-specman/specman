package classman.sketchdiagram.editor;

/** Puts coordinates on the grid of the diagram, if it has one. */
final class GridSnap {
    private final Integer grid;

    /** @param grid the distance of the grid points, null for a diagram without a grid */
    GridSnap(Integer grid) {
        this.grid = grid;
    }

    /** @return the nearest grid point, or the nearest whole number if there is no grid */
    int snap(double coordinate) {
        if (grid == null) {
            return (int) Math.round(coordinate);
        }
        return (int) Math.round(coordinate / grid) * grid;
    }
}

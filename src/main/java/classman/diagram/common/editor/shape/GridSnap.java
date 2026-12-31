package classman.diagram.common.editor.shape;

import java.util.function.BooleanSupplier;

/** Puts coordinates on the grid of the diagram, if it has one, unless the user holds the key which switches the grid
 * off. Then they are put on the nearest whole number. */
public final class GridSnap {
    private final Integer grid;
    private final BooleanSupplier isSuspended;

    /** @param grid the distance of the grid points, null for a diagram without a grid
     * @param isSuspended tells whether the grid is switched off right now, asked at every use */
    public GridSnap(Integer grid, BooleanSupplier isSuspended) {
        this.grid = grid;
        this.isSuspended = isSuspended;
    }

    /** @return true while the user holds the key which switches the grid off, which switches off the other help of the
     * drag (inclining to neighbors) as well */
    public boolean isSuspended() {
        return isSuspended.getAsBoolean();
    }

    /** @return the nearest grid point, or the nearest whole number if there is no grid or it is switched off */
    public int snap(double coordinate) {
        if (grid == null || isSuspended()) {
            return (int) Math.round(coordinate);
        }
        return (int) Math.round(coordinate / grid) * grid;
    }
}

package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.GridSnap;

import java.awt.geom.Point2D;

/** The pulling open of a new shape, whose top left corner was set where the mouse was pressed. The shape follows the
 * mouse with its bottom right corner, on the grid, and stays at least as large as the subclass says. The element is not
 * part of the operation until the drag has ended, so there is nothing to put back. */
abstract class PlacementDrag extends SketchDrag {
    private final int x;
    private final int y;
    private final GridSnap snap;
    private boolean moved;

    /** @param x the left edge of the shape, where it is pressed
     * @param y the top edge of the shape */
    PlacementDrag(int x, int y, GridSnap snap) {
        this.x = x;
        this.y = y;
        this.snap = snap;
    }

    /** Sets the size of the shape, which the subclass raises to what it needs at least. */
    abstract void place(int wantedWidth, int wantedHeight);

    @Override
    boolean hasMoved() {
        return moved;
    }

    @Override
    void to(Point2D at) {
        to(at, false);
    }

    /** With Shift the shape gets as long a side in both directions as the mouse asks for in the longer one: a square, a
     * circle. */
    @Override
    void to(Point2D at, boolean keepsProportions) {
        int wantedWidth = snap.snap(at.getX()) - x;
        int wantedHeight = snap.snap(at.getY()) - y;
        if (keepsProportions) {
            int side = Math.max(wantedWidth, wantedHeight);
            place(side, side);
        }
        else {
            place(wantedWidth, wantedHeight);
        }
        moved = true;
    }

    @Override
    void cancel() {
    }
}

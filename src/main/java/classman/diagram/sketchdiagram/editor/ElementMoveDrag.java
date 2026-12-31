package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.GridSnap;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The dragging of the selected elements over the diagram. It moves them in the model as the mouse moves, so that their
 * top left corner is on the grid, and can put them back. */
final class ElementMoveDrag extends SketchDrag {
    private final SketchMover mover;
    private final List<AbstractElementModel_V001> moved;
    private final Rectangle2D startBounds;
    private final Point2D pressedAt;
    private final GridSnap snap;
    private int movedX;
    private int movedY;

    /** @param startBounds the smallest rectangle around the moved elements before the drag */
    ElementMoveDrag(SketchMover mover, List<AbstractElementModel_V001> moved, Rectangle2D startBounds,
                    Point2D pressedAt, GridSnap snap) {
        this.mover = mover;
        this.moved = List.copyOf(moved);
        this.startBounds = startBounds;
        this.pressedAt = pressedAt;
        this.snap = snap;
    }

    @Override
    boolean hasMoved() {
        return movedX != 0 || movedY != 0;
    }

    /** Puts the elements where they are when the mouse is at the given point. */
    @Override
    void to(Point2D at) {
        int totalX = snap.snap(startBounds.getX() + at.getX() - pressedAt.getX()) - (int) Math.round(startBounds.getX());
        int totalY = snap.snap(startBounds.getY() + at.getY() - pressedAt.getY()) - (int) Math.round(startBounds.getY());
        translateBy(totalX - movedX, totalY - movedY);
        movedX = totalX;
        movedY = totalY;
    }

    /** Puts everything back where it was before the first move. */
    @Override
    void cancel() {
        translateBy(-movedX, -movedY);
        movedX = 0;
        movedY = 0;
    }

    private void translateBy(int dx, int dy) {
        for (AbstractElementModel_V001 element : moved) {
            mover.translate(element, dx, dy);
        }
    }
}

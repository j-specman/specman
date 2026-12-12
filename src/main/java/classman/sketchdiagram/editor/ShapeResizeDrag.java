package classman.sketchdiagram.editor;

import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

/** The dragging of a handle which changes the size of a shape. The edges the handle stands on follow the mouse, on the
 * grid, the opposite edges stay. The shape doesn't get narrower than {@link #MINIMUM_WIDTH} or lower than its text needs. */
final class ShapeResizeDrag extends SketchDrag {
    static final int MINIMUM_WIDTH = 20;

    private final AbstractShapeModel_V001 shape;
    private final ShapeHandle handle;
    private final GridSnap snap;
    private final ToDoubleFunction<AbstractShapeModel_V001> minimumHeight;
    private final int xBefore;
    private final int yBefore;
    private final int widthBefore;
    private final Integer heightBefore;
    private final double right;
    private final double bottom;

    /** @param startFrame the shape as it is drawn before the drag, with the height it has grown to
     * @param minimumHeight tells the height which the text of the shape needs at the width it has now */
    ShapeResizeDrag(AbstractShapeModel_V001 shape, ShapeHandle handle, Rectangle2D startFrame, GridSnap snap,
                    ToDoubleFunction<AbstractShapeModel_V001> minimumHeight) {
        this.shape = shape;
        this.handle = handle;
        this.snap = snap;
        this.minimumHeight = minimumHeight;
        this.xBefore = shape.x;
        this.yBefore = shape.y;
        this.widthBefore = shape.width;
        this.heightBefore = shape.height;
        this.right = startFrame.getMaxX();
        this.bottom = startFrame.getMaxY();
    }

    @Override
    boolean hasMoved() {
        return shape.x != xBefore || shape.y != yBefore || shape.width != widthBefore
            || !Objects.equals(shape.height, heightBefore);
    }

    @Override
    void to(Point2D at) {
        resizeHorizontally(at.getX());
        if (handle.changesHeight()) {
            resizeVertically(at.getY());
        }
    }

    private void resizeHorizontally(double mouseX) {
        if (handle.movesWest) {
            shape.x = (int) Math.min(snap.snap(mouseX), right - MINIMUM_WIDTH);
            shape.width = (int) Math.round(right - shape.x);
        }
        else if (handle.movesEast) {
            shape.width = Math.max(snap.snap(mouseX) - xBefore, MINIMUM_WIDTH);
        }
    }

    /** Sets the height and, for a top edge, the top so that the bottom stays, after the width has been set, because the
     * text may need another height at another width. */
    private void resizeVertically(double mouseY) {
        double wantedHeight;
        if (handle.movesNorth) {
            wantedHeight = bottom - snap.snap(mouseY);
        }
        else {
            wantedHeight = snap.snap(mouseY) - yBefore;
        }
        int height = (int) Math.ceil(Math.max(wantedHeight, minimumHeight.applyAsDouble(shape)));
        shape.height = height;
        if (handle.movesNorth) {
            shape.y = (int) Math.round(bottom - height);
        }
    }

    @Override
    void cancel() {
        shape.x = xBefore;
        shape.y = yBefore;
        shape.width = widthBefore;
        shape.height = heightBefore;
    }
}

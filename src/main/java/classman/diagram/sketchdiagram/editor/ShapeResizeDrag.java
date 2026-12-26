package classman.diagram.sketchdiagram.editor;

import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.TextFieldModel_V001;
import classman.diagram.sketchdiagram.render.SketchShapeLayouter;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.ToDoubleFunction;

/** The dragging of a handle which changes the size of a shape. The edges the handle stands on follow the mouse, on the
 * grid, the opposite edges stay. The shape doesn't get narrower than {@link #MINIMUM_WIDTH} (a shape without text: smaller) or lower than its text needs. */
final class ShapeResizeDrag extends SketchDrag {
    /** The least width of a shape with a text; a shape without text may be as small as {@link
     * SketchShapeLayouter#LEAST_EMPTY_SIZE}. */
    static final int MINIMUM_WIDTH = 20;

    private final AbstractShapeModel_V001 shape;
    private final int minimumWidth;
    private final ShapeHandle handle;
    private final GridSnap snap;
    private final ToDoubleFunction<AbstractShapeModel_V001> minimumHeight;
    private final BooleanSupplier isFromCenter;
    private final int xBefore;
    private final int yBefore;
    private final int widthBefore;
    private final Integer heightBefore;
    private final double right;
    private final double bottom;
    private final double startWidth;
    private final double startHeight;
    private final double centerX;
    private final double centerY;

    /** @param startFrame the shape as it is drawn before the drag, with the height it has grown to
     * @param minimumHeight tells the height which the text of the shape needs at the width it has now
     * @param isFromCenter tells whether the shape is scaled around its center: the opposite edges move the other way */
    ShapeResizeDrag(AbstractShapeModel_V001 shape, ShapeHandle handle, Rectangle2D startFrame, GridSnap snap,
                    ToDoubleFunction<AbstractShapeModel_V001> minimumHeight, BooleanSupplier isFromCenter) {
        this.shape = shape;
        this.minimumWidth = minimumWidthOf(shape);
        this.handle = handle;
        this.snap = snap;
        this.minimumHeight = minimumHeight;
        this.isFromCenter = isFromCenter;
        this.xBefore = shape.x;
        this.yBefore = shape.y;
        this.widthBefore = shape.width;
        this.heightBefore = shape.height;
        this.right = startFrame.getMaxX();
        this.bottom = startFrame.getMaxY();
        this.startWidth = startFrame.getWidth();
        this.startHeight = startFrame.getHeight();
        this.centerX = startFrame.getCenterX();
        this.centerY = startFrame.getCenterY();
    }

    @Override
    boolean hasMoved() {
        return shape.x != xBefore || shape.y != yBefore || shape.width != widthBefore
            || !Objects.equals(shape.height, heightBefore);
    }

    /** @return the least width of the shape: {@link #MINIMUM_WIDTH} for a box or an ellipse with a text, the least size of an
     * empty one for one without, and the same for a text field, which is only as wide as its text and may stand in a narrow
     * bar */
    static int minimumWidthOf(AbstractShapeModel_V001 shape) {
        boolean isSmallAllowed = SketchShapeLayouter.hasNoText(shape) || shape instanceof TextFieldModel_V001;
        return isSmallAllowed ? (int) SketchShapeLayouter.LEAST_EMPTY_SIZE : MINIMUM_WIDTH;
    }

    @Override
    void to(Point2D at) {
        to(at, false);
    }

    /** A corner handle with Shift keeps the proportions of the shape as it was drawn: the mouse decides how many times
     * larger it gets, the width or the height, whichever the mouse asks more of, is on the grid. At the least size, which
     * the text decides, the shape stops. Other handles do as without Shift. While the key for it is held, the shape is
     * scaled around its center instead of keeping the opposite edges. */
    @Override
    void to(Point2D at, boolean keepsProportions) {
        boolean isProportional = keepsProportions && handle.isCorner();
        if (isFromCenter.getAsBoolean()) {
            resizeAroundCenter(at, isProportional);
        }
        else if (isProportional) {
            resizeProportionally(at);
        }
        else {
            resizeHorizontally(at.getX());
            if (handle.changesHeight()) {
                resizeVertically(at.getY());
            }
        }
    }

    /** The edges of the handle follow the mouse and the opposite edges the other way, so the center stays where it was. */
    private void resizeAroundCenter(Point2D at, boolean isProportional) {
        double wantedWidth = startWidth;
        double wantedHeight = startHeight;
        if (handle.movesWest) {
            wantedWidth = 2 * (centerX - snap.snap(at.getX()));
        }
        else if (handle.movesEast) {
            wantedWidth = 2 * (snap.snap(at.getX()) - centerX);
        }
        if (handle.movesNorth) {
            wantedHeight = 2 * (centerY - snap.snap(at.getY()));
        }
        else if (handle.movesSouth) {
            wantedHeight = 2 * (snap.snap(at.getY()) - centerY);
        }
        if (isProportional) {
            double scale = Math.max(wantedWidth / startWidth, wantedHeight / startHeight);
            wantedWidth = startWidth * scale;
            wantedHeight = startHeight * scale;
        }
        boolean changesWidth = handle.movesWest || handle.movesEast;
        int width = changesWidth ? (int) Math.max(minimumWidth, Math.round(wantedWidth)) : widthBefore;
        shape.width = width;
        int height = (int) Math.ceil(Math.max(wantedHeight, minimumHeight.applyAsDouble(shape)));
        if (isProportional && height > Math.round(wantedHeight)) {
            width = (int) Math.max(width, Math.ceil(height * startWidth / startHeight));
            shape.width = width;
        }
        if (changesWidth) {
            shape.x = (int) Math.round(centerX - width / 2.0);
        }
        if (handle.changesHeight()) {
            shape.height = height;
            shape.y = (int) Math.round(centerY - height / 2.0);
        }
    }

    private void resizeProportionally(Point2D at) {
        double wantedWidth = handle.movesWest ? right - snap.snap(at.getX()) : snap.snap(at.getX()) - xBefore;
        double wantedHeight = handle.movesNorth ? bottom - snap.snap(at.getY()) : snap.snap(at.getY()) - yBefore;
        double scale = Math.max(wantedWidth / startWidth, wantedHeight / startHeight);
        int width = (int) Math.max(minimumWidth, Math.round(startWidth * scale));
        shape.width = width;
        int height = (int) Math.round(width * startHeight / startWidth);
        int textHeight = (int) Math.ceil(minimumHeight.applyAsDouble(shape));
        if (height < textHeight) {
            height = textHeight;
            width = (int) Math.max(width, Math.ceil(height * startWidth / startHeight));
            shape.width = width;
        }
        shape.height = height;
        if (handle.movesWest) {
            shape.x = (int) Math.round(right - width);
        }
        if (handle.movesNorth) {
            shape.y = (int) Math.round(bottom - height);
        }
    }

    private void resizeHorizontally(double mouseX) {
        if (handle.movesWest) {
            shape.x = (int) Math.min(snap.snap(mouseX), right - minimumWidth);
            shape.width = (int) Math.round(right - shape.x);
        }
        else if (handle.movesEast) {
            shape.width = Math.max(snap.snap(mouseX) - xBefore, minimumWidth);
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

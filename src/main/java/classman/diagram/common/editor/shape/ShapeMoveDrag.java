package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.awt.geom.Point2D;

/** The dragging of a shape over the diagram: it moves by the distance which the mouse has gone since it was pressed,
 * in whole units. */
public final class ShapeMoveDrag implements ShapeDrag {
    private final AbstractShapeModel_V001 shape;
    private final Point2D pressedAt;
    private final int xBefore;
    private final int yBefore;

    public ShapeMoveDrag(AbstractShapeModel_V001 shape, Point2D pressedAt) {
        this.shape = shape;
        this.pressedAt = pressedAt;
        this.xBefore = shape.x;
        this.yBefore = shape.y;
    }

    @Override
    public boolean hasMoved() {
        return shape.x != xBefore || shape.y != yBefore;
    }

    @Override
    public void to(Point2D at, boolean keepsProportions) {
        shape.x = xBefore + (int) Math.round(at.getX() - pressedAt.getX());
        shape.y = yBefore + (int) Math.round(at.getY() - pressedAt.getY());
    }

    @Override
    public void cancel() {
        shape.x = xBefore;
        shape.y = yBefore;
    }
}

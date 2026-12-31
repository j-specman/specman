package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.Handles;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Where the handles of a selected shape stand, and which one the mouse is on. */
public final class ShapeHandles {
    private ShapeHandles() {}

    /** @param frame the rectangle on which the handles stand
     * @param radius the radius of the corners of a box, 0 for the other shapes
     * @return the points of the wanted handles, in the order of the handles */
    public static List<Point2D> pointsOf(List<ShapeHandle> handles, Rectangle2D frame, int radius,
                                         Predicate<ShapeHandle> wanted) {
        List<Point2D> points = new ArrayList<>();
        for (ShapeHandle handle : handles) {
            if (wanted.test(handle)) {
                points.add(handle.pointOn(frame, radius));
            }
        }
        return points;
    }

    /** @return the handle which is at most the tolerance away from the point, null if there is none. Where the radius
     * handle stands on the handle of the top left corner, or close to it, a point at its right takes the radius handle
     * and one at its left the corner. */
    public static ShapeHandle at(List<ShapeHandle> handles, Rectangle2D frame, int radius, Point2D at, double tolerance) {
        if (handles.isEmpty()) {
            return null;
        }
        List<Point2D> points = pointsOf(handles, frame, radius, handle -> true);
        int index = Handles.indexAt(points, at, tolerance);
        if (index < 0) {
            return null;
        }
        if (handles.get(index) == ShapeHandle.RADIUS) {
            int corner = handles.indexOf(ShapeHandle.NORTH_WEST);
            boolean isLeftOfRadiusHandle = at.getX() <= points.get(index).getX();
            if (isLeftOfRadiusHandle && points.get(corner).distance(at) <= tolerance) {
                return ShapeHandle.NORTH_WEST;
            }
        }
        return handles.get(index);
    }

    /** @return the drag which taking hold of the handle starts: the radius handle changes the radius of a box, the others
     * the size of the shape
     * @param frame the shape as it is drawn
     * @param minimumHeight tells the height which the text of the shape needs at the width it has now
     * @param isFromCenter tells whether the shape is scaled around its center */
    public static ShapeDrag dragOf(ShapeHandle handle, AbstractShapeModel_V001 shape, Rectangle2D frame, GridSnap snap,
                                   ToDoubleFunction<AbstractShapeModel_V001> minimumHeight,
                                   BooleanSupplier isFromCenter) {
        if (handle == ShapeHandle.RADIUS) {
            return new RadiusDrag((BoxModel_V001) shape, frame);
        }
        return new ShapeResizeDrag(shape, handle, frame, snap, minimumHeight, isFromCenter);
    }
}

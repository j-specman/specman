package classman.diagram.common.editor.shape;

import java.awt.geom.Point2D;

/** A drag of a handle of a shape, which changes the shape as the mouse moves and can put it back. */
public interface ShapeDrag {

    /** @return true once the drag has changed the shape */
    boolean hasMoved();

    /** Shows the shape as it is when the mouse is at the given point, with the proportions kept if the drag can do
     * that (a corner handle of a size). */
    void to(Point2D at, boolean keepsProportions);

    /** Shows the shape as it is when the mouse is at the given point. */
    default void to(Point2D at) {
        to(at, false);
    }

    /** Puts the shape back as it was before the first move. */
    void cancel();
}

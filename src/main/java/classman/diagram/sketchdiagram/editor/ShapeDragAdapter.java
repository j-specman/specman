package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeDrag;

import java.awt.geom.Point2D;

/** Lets the sketch editor hold a drag which it shares with the other kinds of diagram like one of its own. */
final class ShapeDragAdapter extends SketchDrag {
    private final ShapeDrag drag;

    ShapeDragAdapter(ShapeDrag drag) {
        this.drag = drag;
    }

    @Override
    boolean hasMoved() {
        return drag.hasMoved();
    }

    @Override
    void to(Point2D at) {
        drag.to(at);
    }

    @Override
    void to(Point2D at, boolean keepsProportions) {
        drag.to(at, keepsProportions);
    }

    @Override
    void cancel() {
        drag.cancel();
    }
}

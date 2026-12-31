package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.GridSnap;
import classman.diagram.common.editor.shape.ShapeResizeDrag;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.util.function.ToDoubleFunction;

/** The pulling open of a new box or ellipse. It doesn't get narrower than {@link ShapeResizeDrag#minimumWidthOf} or lower
 * than its text needs. */
final class BoxPlacementDrag extends PlacementDrag {
    private final AbstractShapeModel_V001 shape;
    private final ToDoubleFunction<AbstractShapeModel_V001> minimumHeight;

    /** @param minimumHeight tells the height which the text of the shape needs at the width it has now */
    BoxPlacementDrag(AbstractShapeModel_V001 shape, GridSnap snap, ToDoubleFunction<AbstractShapeModel_V001> minimumHeight) {
        super(shape.x, shape.y, snap);
        this.shape = shape;
        this.minimumHeight = minimumHeight;
    }

    @Override
    void place(int wantedWidth, int wantedHeight) {
        shape.width = Math.max(wantedWidth, ShapeResizeDrag.minimumWidthOf(shape));
        shape.height = (int) Math.ceil(Math.max(wantedHeight, minimumHeight.applyAsDouble(shape)));
    }
}

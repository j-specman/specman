package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.GridSnap;
import classman.diagram.common.editor.shape.PlacementDrag;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;

/** The pulling open of a new closed line, whose corners are stretched to the rectangle which is pulled open. It doesn't
 * get smaller than {@link LineResizeDrag#MINIMUM_SIZE}. */
final class ClosedLinePlacementDrag extends PlacementDrag {
    private final LineModel_V001 line;
    private final SketchShapeKind kind;
    private final int x;
    private final int y;
    private final SketchShapeFactory factory;

    /** @param x the left edge of the rectangle around the line
     * @param y the top edge of the rectangle */
    ClosedLinePlacementDrag(LineModel_V001 line, SketchShapeKind kind, int x, int y, GridSnap snap,
                            SketchShapeFactory factory) {
        super(x, y, snap);
        this.line = line;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.factory = factory;
    }

    @Override
    protected void place(int wantedWidth, int wantedHeight) {
        factory.place(line, kind, x, y, Math.max(wantedWidth, LineResizeDrag.MINIMUM_SIZE),
            Math.max(wantedHeight, LineResizeDrag.MINIMUM_SIZE));
    }
}

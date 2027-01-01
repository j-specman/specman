package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.util.function.ToDoubleFunction;

/** The pulling open of a new text field or text, which gets the width the mouse asks for, at least {@link
 * ShapeResizeDrag#MINIMUM_WIDTH}. It gets a height only if the mouse pulls it higher than its text needs: otherwise it is
 * as high as its text, as one which is not pulled. */
public final class TextFieldPlacementDrag extends PlacementDrag {
    private final AbstractShapeModel_V001 field;
    private final ToDoubleFunction<AbstractShapeModel_V001> minimumHeight;

    /** @param minimumHeight tells the height which the text of the field needs at the width it has now */
    public TextFieldPlacementDrag(AbstractShapeModel_V001 field, GridSnap snap,
                                  ToDoubleFunction<AbstractShapeModel_V001> minimumHeight) {
        super(field.x, field.y, snap);
        this.field = field;
        this.minimumHeight = minimumHeight;
    }

    @Override
    protected void place(int wantedWidth, int wantedHeight) {
        field.width = Math.max(wantedWidth, ShapeResizeDrag.minimumWidthOf(field));
        field.height = wantedHeight > minimumHeight.applyAsDouble(field) ? Integer.valueOf(wantedHeight) : null;
    }
}

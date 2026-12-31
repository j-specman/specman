package classman.diagram.common.model.v001.change;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import static classman.diagram.common.model.v001.change.TextSlot_V001.optional;

/** Knows the text of a shape which a change set can change. */
public final class ShapeTextSlots_V001 {

    private ShapeTextSlots_V001() {
    }

    public static TextSlot_V001 textOf(AbstractShapeModel_V001 shape) {
        return optional(() -> shape.text, text -> shape.text = text,
            () -> shape.textChange, mark -> shape.textChange = mark);
    }
}

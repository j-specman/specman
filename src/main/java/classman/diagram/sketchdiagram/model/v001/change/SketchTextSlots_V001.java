package classman.diagram.sketchdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.model.v001.change.TextSlot_V001.optional;

/** Knows every text of a sketch diagram which a change set can change, so that nobody else has to. */
public final class SketchTextSlots_V001 {

    private SketchTextSlots_V001() {
    }

    public static TextSlot_V001 textOf(AbstractShapeModel_V001 shape) {
        return optional(() -> shape.text, text -> shape.text = text,
            () -> shape.textChange, mark -> shape.textChange = mark);
    }

    static List<TextSlot_V001> of(SketchDiagramModel_V001 model) {
        List<TextSlot_V001> slots = new ArrayList<>();
        slots.add(optional(() -> model.name, text -> model.name = text,
            () -> model.nameChange, mark -> model.nameChange = mark));
        model.allElements().stream().filter(AbstractShapeModel_V001.class::isInstance)
            .forEach(element -> slots.add(textOf((AbstractShapeModel_V001) element)));
        return slots;
    }
}

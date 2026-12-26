package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.TaggedValueModel_V001;

import static classman.diagram.common.model.v001.change.TextSlot_V001.mandatory;
import static classman.diagram.common.model.v001.change.TextSlot_V001.optional;

/** Knows the texts of a tagged value which a change set can change, for every kind of diagram which has them. */
public final class TaggedValueSlots_V001 {

    private TaggedValueSlots_V001() {
    }

    /** The key, which a tagged value always has. */
    public static TextSlot_V001 keyOf(TaggedValueModel_V001 tag) {
        return mandatory(() -> tag.key, text -> tag.key = text, () -> tag.keyChange, mark -> tag.keyChange = mark);
    }

    /** The value, which may be missing. */
    public static TextSlot_V001 valueOf(TaggedValueModel_V001 tag) {
        return optional(() -> tag.value, text -> tag.value = text, () -> tag.valueChange, mark -> tag.valueChange = mark);
    }
}

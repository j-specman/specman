package classman.diagram.sequencediagram.model.v001.change;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.model.v001.change.ShapeTextSlots_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.change.TaggedValueSlots_V001;
import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.model.v001.change.TextSlot_V001.mandatory;
import static classman.diagram.common.model.v001.change.TextSlot_V001.optional;

/** Knows every text of a sequence diagram which a change set can change, so that nobody else has to. */
public final class SequenceTextSlots_V001 {

    private SequenceTextSlots_V001() {
    }

    public static StereotypeSlot_V001 stereotypeSlotOf(LifelineModel_V001 lifeline) {
        TextSlot_V001 text = optional(() -> lifeline.stereotype, stereotype -> lifeline.stereotype = stereotype,
            () -> lifeline.stereotypeChange, mark -> lifeline.stereotypeChange = mark);
        return new StereotypeSlot_V001(text, () -> lifeline.stereotypeElementChange,
            change -> lifeline.stereotypeElementChange = change, () -> lifeline.stereotypeId,
            id -> lifeline.stereotypeId = id);
    }

    public static StereotypeSlot_V001 stereotypeSlotOf(FragmentModel_V001 fragment) {
        TextSlot_V001 text = optional(() -> fragment.stereotype, stereotype -> fragment.stereotype = stereotype,
            () -> fragment.stereotypeChange, mark -> fragment.stereotypeChange = mark);
        return new StereotypeSlot_V001(text, () -> fragment.stereotypeElementChange,
            change -> fragment.stereotypeElementChange = change, () -> fragment.stereotypeId,
            id -> fragment.stereotypeId = id);
    }

    static TextSlot_V001 noteTextOf(SequenceNoteModel_V001 note) {
        return mandatory(() -> note.text, text -> note.text = text,
            () -> note.textChange, mark -> note.textChange = mark);
    }

    static TextSlot_V001 nameOf(LifelineModel_V001 lifeline) {
        return mandatory(() -> lifeline.name, text -> lifeline.name = text,
            () -> lifeline.nameChange, mark -> lifeline.nameChange = mark);
    }

    static TextSlot_V001 typeOf(LifelineModel_V001 lifeline) {
        return optional(() -> lifeline.type, text -> lifeline.type = text,
            () -> lifeline.typeChange, mark -> lifeline.typeChange = mark);
    }

    static List<TextSlot_V001> of(SequenceDiagramModel_V001 model) {
        List<TextSlot_V001> slots = new ArrayList<>();
        slots.add(mandatory(() -> model.name, text -> model.name = text,
            () -> model.nameChange, mark -> model.nameChange = mark));
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            slots.add(nameOf(lifeline));
            slots.add(stereotypeSlotOf(lifeline).textSlot());
            for (TaggedValueModel_V001 tag : lifeline.taggedValues) {
                slots.add(TaggedValueSlots_V001.keyOf(tag));
                slots.add(TaggedValueSlots_V001.valueOf(tag));
            }
            slots.add(typeOf(lifeline));
        }
        for (MessageModel_V001 message : model.messages()) {
            slots.add(optional(() -> message.text, text -> message.text = text,
                () -> message.textChange, mark -> message.textChange = mark));
        }
        for (FragmentModel_V001 fragment : model.fragments()) {
            slots.add(stereotypeSlotOf(fragment).textSlot());
        }
        for (OperandModel_V001 operand : model.operands()) {
            slots.add(optional(() -> operand.guard, text -> operand.guard = text,
                () -> operand.guardChange, mark -> operand.guardChange = mark));
        }
        for (SequenceNoteModel_V001 note : model.notes()) {
            slots.add(noteTextOf(note));
        }
        for (BoxModel_V001 box : model.freeBoxes()) {
            slots.add(ShapeTextSlots_V001.textOf(box));
        }
        return slots;
    }
}

package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.ShapeTextSlots_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.change.TaggedValueSlots_V001;
import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.model.v001.shared.InfoModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.model.v001.shared.Visibility_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.model.v001.change.TextSlot_V001.mandatory;
import static classman.diagram.common.model.v001.change.TextSlot_V001.optional;

/** Knows every text of a diagram which a change set can change, so that nobody else has to. */
final class TextSlots_V001 {

    private TextSlots_V001() {
    }

    static List<TextSlot_V001> of(ClassDiagramModel_V001 model) {
        List<TextSlot_V001> slots = new ArrayList<>();
        slots.add(mandatory(() -> model.name, text -> model.name = text,
            () -> model.nameChange, mark -> model.nameChange = mark));
        for (ClassModel_V001 classModel : model.classes()) {
            addClass(slots, classModel);
        }
        for (AbstractRelationModel_V001 relation : model.relations()) {
            addRelation(slots, relation);
        }
        for (NoteModel_V001 note : model.notes()) {
            slots.add(textOf(note));
        }
        for (BoxModel_V001 box : model.freeBoxes()) {
            slots.add(ShapeTextSlots_V001.textOf(box));
        }
        return slots;
    }

    static TextSlot_V001 nameOf(ClassModel_V001 classModel) {
        return mandatory(() -> classModel.name, text -> classModel.name = text,
            () -> classModel.nameChange, mark -> classModel.nameChange = mark);
    }

    static TextSlot_V001 textOf(NoteModel_V001 note) {
        return mandatory(() -> note.text, text -> note.text = text,
            () -> note.textChange, mark -> note.textChange = mark);
    }

    static TextSlot_V001 labelOf(AbstractRelationModel_V001 relation) {
        return optional(() -> relation.label, text -> relation.label = text,
            () -> relation.labelChange, mark -> relation.labelChange = mark);
    }

    static TextSlot_V001 fromMultiplicityOf(AssociationRelationModel_V001 association) {
        return optional(() -> association.fromMultiplicity, text -> association.fromMultiplicity = text,
            () -> association.fromMultiplicityChange, mark -> association.fromMultiplicityChange = mark);
    }

    static TextSlot_V001 toMultiplicityOf(AssociationRelationModel_V001 association) {
        return optional(() -> association.toMultiplicity, text -> association.toMultiplicity = text,
            () -> association.toMultiplicityChange, mark -> association.toMultiplicityChange = mark);
    }

    static TextSlot_V001 stereotypeOf(ClassModel_V001 classModel) {
        return optional(() -> classModel.stereotype, text -> classModel.stereotype = text,
            () -> classModel.stereotypeChange, mark -> classModel.stereotypeChange = mark);
    }

    static StereotypeSlot_V001 stereotypeSlotOf(ClassModel_V001 classModel) {
        return new StereotypeSlot_V001(stereotypeOf(classModel), () -> classModel.stereotypeElementChange,
            change -> classModel.stereotypeElementChange = change, () -> classModel.stereotypeId,
            id -> classModel.stereotypeId = id);
    }

    private static void addClass(List<TextSlot_V001> slots, ClassModel_V001 classModel) {
        slots.add(nameOf(classModel));
        slots.add(stereotypeOf(classModel));
        for (TaggedValueModel_V001 tag : classModel.taggedValues) {
            slots.add(TaggedValueSlots_V001.keyOf(tag));
            slots.add(TaggedValueSlots_V001.valueOf(tag));
        }
        for (AbstractMemberModel_V001 member : classModel.allMembers()) {
            addMember(slots, member);
        }
    }


    private static void addMember(List<TextSlot_V001> slots, AbstractMemberModel_V001 member) {
        slots.add(visibilityOf(member));
        slots.add(nameOf(member));
        slots.add(typeOf(member));
        for (List<InfoModel_V001> entries : member.entryLists()) {
            for (InfoModel_V001 entry : entries) {
                slots.add(infoOf(entry));
            }
        }
    }

    /** The sign of the visibility is the text, none is no text. */
    static TextSlot_V001 visibilityOf(AbstractMemberModel_V001 member) {
        return optional(() -> member.visibility == null ? null : String.valueOf(member.visibility.sign),
            text -> member.visibility = Visibility_V001.ofSign(text),
            () -> member.visibilityChange, mark -> member.visibilityChange = mark);
    }

    static TextSlot_V001 nameOf(AbstractMemberModel_V001 member) {
        return mandatory(() -> member.name, text -> member.name = text,
            () -> member.nameChange, mark -> member.nameChange = mark);
    }

    static TextSlot_V001 typeOf(AbstractMemberModel_V001 member) {
        return optional(() -> member.type, text -> member.type = text,
            () -> member.typeChange, mark -> member.typeChange = mark);
    }

    static TextSlot_V001 infoOf(InfoModel_V001 info) {
        return optional(() -> info.text, text -> info.text = text,
            () -> info.textChange, mark -> info.textChange = mark);
    }

    private static void addRelation(List<TextSlot_V001> slots, AbstractRelationModel_V001 relation) {
        slots.add(labelOf(relation));
        if (relation instanceof AssociationRelationModel_V001 association) {
            slots.add(fromMultiplicityOf(association));
            slots.add(toMultiplicityOf(association));
        }
    }
}

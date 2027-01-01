package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.model.v001.shared.InfoModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;

import java.util.List;

/** Removes the elements and attributes which go away, the survivors keep their order. */
class ElementRemover_V001 {
    private final VanishingElements_V001 vanishing;

    ElementRemover_V001(VanishingElements_V001 vanishing) {
        this.vanishing = vanishing;
    }

    void remove(ClassDiagramModel_V001 model) {
        model.elements.removeIf(element -> elementVanishes(element));
        for (ClassModel_V001 classModel : model.classes()) {
            if (vanishing.vanishes(classModel.stereotypeElementChange)) {
                TextSlots_V001.stereotypeSlotOf(classModel).clear();
            }
            classModel.taggedValues.removeIf(tag -> vanishing.vanishes(tag.change));
            classModel.attributes.removeIf(attribute -> vanishing.vanishes(attribute.change));
            classModel.methods.removeIf(method -> vanishing.vanishes(method.change));
            for (AbstractMemberModel_V001 member : classModel.allMembers()) {
                for (List<InfoModel_V001> entries : member.entryLists()) {
                    entries.removeIf(entry -> vanishing.vanishes(entry.change));
                }
            }
        }
    }

    private boolean elementVanishes(Object element) {
        if (element instanceof ClassModel_V001 classModel) {
            return vanishing.vanishes(classModel.change);
        }
        if (element instanceof BoxModel_V001 box) {
            return vanishing.vanishes(box.change);
        }
        if (element instanceof LinkModel_V001 link) {
            return vanishing.vanishes(link.change);
        }
        if (element instanceof AbstractRelationModel_V001 relation) {
            return vanishing.relationVanishes(relation);
        }
        if (element instanceof AttachLineModel_V001 line) {
            return vanishing.attachLineVanishes(line);
        }
        return vanishing.noteVanishes((NoteModel_V001) element);
    }
}

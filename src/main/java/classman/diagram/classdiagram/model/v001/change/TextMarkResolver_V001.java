package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.common.model.v001.change.TextSlotResolver_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.model.v001.shared.InfoModel_V001;

import java.util.List;

/**
 * Resolves the text marks of a change set. Accepting keeps the new text, rejecting brings back the backup. An
 * optional text, which is empty or has no backup after that, is gone: the label, type, stereotype, multiplicity, parameter or info
 * item disappears, a tagged value is left with its key.
 */
class TextMarkResolver_V001 {
    private final TextSlotResolver_V001 slotResolver;

    TextMarkResolver_V001(String changeSet, ChangeResolution_V001 resolution) {
        this.slotResolver = new TextSlotResolver_V001(changeSet, resolution);
    }

    void resolve(ClassDiagramModel_V001 model) {
        slotResolver.resolve(TextSlots_V001.of(model));
        removeGoneTexts(model);
    }

    /** Info items without a text are taken out, and a stereotype without a text loses its ID and marks. A tagged value
     * without a value keeps its key. */
    private void removeGoneTexts(ClassDiagramModel_V001 model) {
        for (ClassModel_V001 classModel : model.classes()) {
            if (classModel.stereotype == null) {
                TextSlots_V001.stereotypeSlotOf(classModel).clear();
            }
            for (AbstractMemberModel_V001 member : classModel.allMembers()) {
                for (List<InfoModel_V001> entries : member.entryLists()) {
                    entries.removeIf(entry -> entry.text == null);
                }
            }
        }
    }
}

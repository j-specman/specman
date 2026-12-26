package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.common.model.v001.change.ChangeMarkRenamer_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;

/** Gives the marks of one change set the name of another, for example when two change sets are merged. */
public class ChangeSetRenamer_V001 {

    /** Renames the change set of all element marks and text marks of a diagram. The model is changed in place. */
    public void rename(ClassDiagramModel_V001 model, String from, String to) {
        ElementMarks_V001.replaceAll(model, mark -> ChangeMarkRenamer_V001.renamed(mark, from, to));
        for (TextSlot_V001 slot : TextSlots_V001.of(model)) {
            slot.setMark(ChangeMarkRenamer_V001.renamed(slot.mark(), from, to));
        }
    }
}

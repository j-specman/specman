package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.ChangeMarkRenamer_V001;
import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

/** Gives the marks of one change set the name of another, for example when two change sets are merged. */
public class SketchChangeSetRenamer_V001 {

    /** Renames the change set of all element marks and text marks of a diagram. The model is changed in place. */
    public void rename(SketchDiagramModel_V001 model, String from, String to) {
        for (AbstractElementModel_V001 element : model.allElements()) {
            element.change = ChangeMarkRenamer_V001.renamed(element.change, from, to);
        }
        for (TextSlot_V001 slot : SketchTextSlots_V001.of(model)) {
            slot.setMark(ChangeMarkRenamer_V001.renamed(slot.mark(), from, to));
        }
    }
}

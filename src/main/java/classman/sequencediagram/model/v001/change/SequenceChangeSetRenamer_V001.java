package classman.sequencediagram.model.v001.change;

import classman.classdiagram.model.v001.change.ChangeSetRenamer_V001;
import classman.classdiagram.model.v001.change.TextSlot_V001;
import classman.sequencediagram.model.v001.AbstractSequenceElementModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** Gives the marks of one change set the name of another, for example when two change sets are merged. */
public class SequenceChangeSetRenamer_V001 {

    /** Renames the change set of all element marks and text marks of a diagram. The model is changed in place. */
    public void rename(SequenceDiagramModel_V001 model, String from, String to) {
        for (AbstractSequenceElementModel_V001 element : model.elements) {
            element.change = ChangeSetRenamer_V001.renamed(element.change, from, to);
        }
        for (TextSlot_V001 slot : SequenceTextSlots_V001.of(model)) {
            slot.setMark(ChangeSetRenamer_V001.renamed(slot.mark(), from, to));
        }
    }
}

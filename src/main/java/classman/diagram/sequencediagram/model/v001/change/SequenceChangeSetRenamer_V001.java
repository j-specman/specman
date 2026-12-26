package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.ChangeMarkRenamer_V001;
import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** Gives the marks of one change set the name of another, for example when two change sets are merged. */
public class SequenceChangeSetRenamer_V001 {

    /** Renames the change set of all element marks and text marks of a diagram. The model is changed in place. */
    public void rename(SequenceDiagramModel_V001 model, String from, String to) {
        for (AbstractElementModel_V001 element : model.allElements()) {
            element.change = ChangeMarkRenamer_V001.renamed(element.change, from, to);
        }
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            lifeline.stereotypeElementChange = ChangeMarkRenamer_V001.renamed(lifeline.stereotypeElementChange, from, to);
            for (TaggedValueModel_V001 tag : lifeline.taggedValues) {
                tag.change = ChangeMarkRenamer_V001.renamed(tag.change, from, to);
            }
        }
        for (FragmentModel_V001 fragment : model.fragments()) {
            fragment.stereotypeElementChange = ChangeMarkRenamer_V001.renamed(fragment.stereotypeElementChange, from, to);
        }
        for (TextSlot_V001 slot : SequenceTextSlots_V001.of(model)) {
            slot.setMark(ChangeMarkRenamer_V001.renamed(slot.mark(), from, to));
        }
    }
}

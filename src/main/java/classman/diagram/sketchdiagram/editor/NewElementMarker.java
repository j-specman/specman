package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Knows which elements the diagram had when it was last loaded or reported, so that what has come since can be marked
 * as added by the change set. Whatever way an element comes into the diagram, it is new then. A group is no change. */
final class NewElementMarker {
    private Set<AbstractElementModel_V001> known = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Takes the elements which the diagram has now as the ones which are not new. */
    void remember(SketchDiagramModel_V001 model) {
        known = Collections.newSetFromMap(new IdentityHashMap<>());
        known.addAll(model.allElements());
    }

    /** Marks the elements which are new and not marked as added by the change set.
     * @return true if an element was marked */
    boolean markNew(SketchDiagramModel_V001 model, String changeSet) {
        boolean marked = false;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (!known.contains(element) && !(element instanceof GroupModel_V001) && element.change == null) {
                element.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
                marked = true;
            }
        }
        return marked;
    }
}

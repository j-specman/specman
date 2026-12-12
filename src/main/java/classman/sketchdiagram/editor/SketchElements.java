package classman.sketchdiagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sketchdiagram.model.v001.GroupModel_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Where the elements of a sketch are in its tree of groups. */
final class SketchElements {
    private SketchElements() {
    }

    /** @return the element of the top level which is the element or holds it in its groups, null if the diagram doesn't
     * have it */
    static AbstractElementModel_V001 outermostOf(SketchDiagramModel_V001 model, AbstractElementModel_V001 element) {
        for (AbstractElementModel_V001 topLevel : model.elements) {
            if (withMembers(List.of(topLevel)).contains(element)) {
                return topLevel;
            }
        }
        return null;
    }

    /** @return the elements and, for each group among them, its members and theirs */
    static Set<AbstractElementModel_V001> withMembers(Collection<AbstractElementModel_V001> elements) {
        Set<AbstractElementModel_V001> result = Collections.newSetFromMap(new IdentityHashMap<>());
        collect(new ArrayList<>(elements), result);
        return result;
    }

    private static void collect(List<AbstractElementModel_V001> level, Set<AbstractElementModel_V001> result) {
        for (AbstractElementModel_V001 element : level) {
            result.add(element);
            if (element instanceof GroupModel_V001 group) {
                collect(group.members, result);
            }
        }
    }
}

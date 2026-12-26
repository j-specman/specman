package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.OutlineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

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

    /** @return the elements from the one of the top level down to the element, which is the last; empty if the diagram
     * doesn't have the element */
    static List<AbstractElementModel_V001> chainTo(SketchDiagramModel_V001 model, AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> chain = new ArrayList<>();
        return extendChain(model.elements, element, chain) ? chain : List.of();
    }

    private static boolean extendChain(List<AbstractElementModel_V001> level, AbstractElementModel_V001 element,
                                       List<AbstractElementModel_V001> chain) {
        for (AbstractElementModel_V001 candidate : level) {
            chain.add(candidate);
            if (candidate == element
                || candidate instanceof GroupModel_V001 group && extendChain(group.members, element, chain)) {
                return true;
            }
            chain.remove(chain.size() - 1);
        }
        return false;
    }

    /** @return the list which holds the element: the top level of the model, or the members of a group; null if the
     * diagram doesn't have the element */
    static List<AbstractElementModel_V001> levelOf(SketchDiagramModel_V001 model, AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> chain = chainTo(model, element);
        if (chain.size() < 2) {
            return chain.isEmpty() ? null : model.elements;
        }
        return ((GroupModel_V001) chain.get(chain.size() - 2)).members;
    }

    /** @return the outline of a box, ellipse or line, null for the other elements */
    static OutlineModel_V001 outlineOf(AbstractElementModel_V001 element) {
        if (element instanceof AbstractOutlinedShapeModel_V001 shape) {
            return shape.outline;
        }
        return element instanceof LineModel_V001 line ? line.outline : null;
    }

    /** @return true if the list holds the element itself, not just an equal one */
    static boolean holds(List<AbstractElementModel_V001> level, AbstractElementModel_V001 element) {
        return level.stream().anyMatch(candidate -> candidate == element);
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

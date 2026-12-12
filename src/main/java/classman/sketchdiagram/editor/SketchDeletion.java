package classman.sketchdiagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sketchdiagram.model.v001.GroupModel_V001;
import classman.sketchdiagram.model.v001.LineModel_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Removes elements from a sketch and what can't stay without them: the lines glued to a removed shape or closed line,
 * and groups without members. */
final class SketchDeletion {

    void delete(SketchDiagramModel_V001 model, Collection<AbstractElementModel_V001> elements) {
        Set<AbstractElementModel_V001> removed = SketchElements.withMembers(elements);
        boolean grew = true;
        while (grew) {
            grew = addLinesGluedTo(model, removed);
        }
        removeFrom(model.elements, removed);
        removeEmptyGroups(model.elements);
    }

    /** @return true if a line was added to the removed elements, which may be a closed line others are glued to */
    private boolean addLinesGluedTo(SketchDiagramModel_V001 model, Set<AbstractElementModel_V001> removed) {
        Set<String> removedIds = new HashSet<>();
        for (AbstractElementModel_V001 element : removed) {
            if (element.id != null) {
                removedIds.add(element.id);
            }
        }
        boolean added = false;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (element instanceof LineModel_V001 line && !removed.contains(line) && isGluedToOneOf(line, removedIds)) {
                removed.add(line);
                added = true;
            }
        }
        return added;
    }

    private boolean isGluedToOneOf(LineModel_V001 line, Set<String> ids) {
        return line.start.isGlued() && ids.contains(line.start.shapeId)
            || line.end.isGlued() && ids.contains(line.end.shapeId);
    }

    private void removeFrom(List<AbstractElementModel_V001> level, Set<AbstractElementModel_V001> removed) {
        level.removeIf(removed::contains);
        for (AbstractElementModel_V001 element : level) {
            if (element instanceof GroupModel_V001 group) {
                removeFrom(group.members, removed);
            }
        }
    }

    private void removeEmptyGroups(List<AbstractElementModel_V001> level) {
        for (AbstractElementModel_V001 element : new ArrayList<>(level)) {
            if (element instanceof GroupModel_V001 group) {
                removeEmptyGroups(group.members);
                if (group.members.isEmpty()) {
                    level.remove(group);
                }
            }
        }
    }
}

package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Finds the elements of one change set resolution which go away: the ones whose mark says so, the members of a group
 * which goes, the lines glued to a shape or closed line which goes (also those glued to such a line), and the groups
 * which have no member left.
 */
final class SketchVanishingElements_V001 {
    private final String changeSet;
    private final ChangeResolution_V001 resolution;
    private final Set<AbstractElementModel_V001> vanishing = Collections.newSetFromMap(new IdentityHashMap<>());

    SketchVanishingElements_V001(String changeSet, ChangeResolution_V001 resolution) {
        this.changeSet = changeSet;
        this.resolution = resolution;
    }

    /** @return the elements which go, compared by identity */
    Set<AbstractElementModel_V001> in(SketchDiagramModel_V001 model) {
        collectMarked(model.elements, false);
        boolean grew = true;
        while (grew) {
            grew = addLinesGluedToVanishing(model);
        }
        addEmptiedGroups(model.elements);
        return vanishing;
    }

    private void collectMarked(List<AbstractElementModel_V001> level, boolean parentGoes) {
        for (AbstractElementModel_V001 element : level) {
            boolean goes = parentGoes || resolution.removesElement(element.change, changeSet);
            if (goes) {
                vanishing.add(element);
            }
            if (element instanceof GroupModel_V001 group) {
                collectMarked(group.members, goes);
            }
        }
    }

    /** @return true if a line was added, which may be a closed line that others are glued to */
    private boolean addLinesGluedToVanishing(SketchDiagramModel_V001 model) {
        Set<String> vanishingIds = new HashSet<>();
        for (AbstractElementModel_V001 element : vanishing) {
            if (element.id != null) {
                vanishingIds.add(element.id);
            }
        }
        boolean added = false;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (element instanceof LineModel_V001 line && !vanishing.contains(line) && isGluedToOneOf(line, vanishingIds)) {
                vanishing.add(line);
                added = true;
            }
        }
        return added;
    }

    private boolean isGluedToOneOf(LineModel_V001 line, Set<String> ids) {
        return line.start.isGlued() && ids.contains(line.start.shapeId)
            || line.end.isGlued() && ids.contains(line.end.shapeId);
    }

    /** A group without any member left can't stay. */
    private boolean addEmptiedGroups(List<AbstractElementModel_V001> level) {
        boolean allGo = true;
        for (AbstractElementModel_V001 element : level) {
            if (element instanceof GroupModel_V001 group && !vanishing.contains(group)
                && addEmptiedGroups(group.members)) {
                vanishing.add(group);
            }
            allGo &= vanishing.contains(element);
        }
        return allGo;
    }
}

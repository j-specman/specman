package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.ElementOrdering;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Grouping and ungrouping of the elements of one level of a sketch (the top level, or the members of a group, given
 * as the list which holds them). */
final class SketchArrangement {

    /** @return true if the selection is something which can be grouped: two elements at least */
    boolean canGroup(List<AbstractElementModel_V001> selection) {
        return selection.size() >= 2;
    }

    /** @return true if the selection has a group which can be ungrouped */
    boolean canUngroup(List<AbstractElementModel_V001> selection) {
        return selection.stream().anyMatch(element -> element instanceof GroupModel_V001);
    }

    /** Puts the selected elements into a new group, which stands where the topmost of them stood. The members keep their
     * order. Nothing happens if fewer than two elements are selected.
     * @return the new group, null if there is none */
    GroupModel_V001 group(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection, String id) {
        if (!canGroup(selection)) {
            return null;
        }
        Set<AbstractElementModel_V001> selected = ElementOrdering.identitySet(selection);
        GroupModel_V001 group = new GroupModel_V001();
        group.id = id;
        int topmost = 0;
        for (int index = 0; index < level.size(); index++) {
            if (selected.contains(level.get(index))) {
                group.members.add(level.get(index));
                topmost = index;
            }
        }
        level.removeAll(group.members);
        level.add(topmost - group.members.size() + 1, group);
        return group;
    }

    /** Replaces the selected groups by their members, at the place of the group.
     * @return the selection after the groups are gone: their members, and the selected elements which are no groups */
    List<AbstractElementModel_V001> ungroup(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = ElementOrdering.identitySet(selection);
        List<AbstractElementModel_V001> rebuilt = new ArrayList<>();
        List<AbstractElementModel_V001> after = new ArrayList<>();
        for (AbstractElementModel_V001 element : level) {
            if (selected.contains(element) && element instanceof GroupModel_V001 group) {
                rebuilt.addAll(group.members);
                after.addAll(group.members);
            }
            else {
                rebuilt.add(element);
                if (selected.contains(element)) {
                    after.add(element);
                }
            }
        }
        level.clear();
        level.addAll(rebuilt);
        return after;
    }
}

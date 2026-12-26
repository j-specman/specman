package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** Grouping, ungrouping and the order of the elements of one level of a sketch (the top level, or the members of a
 * group, given as the list which holds them). The order is the z-order: what stands later is drawn on top. */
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
        Set<AbstractElementModel_V001> selected = identitySet(selection);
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
        Set<AbstractElementModel_V001> selected = identitySet(selection);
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

    /** Puts the selected elements on top of all others, in their order.
     * @return true if the order has changed */
    boolean toFront(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(level, selection);
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        return reorder(level, others, chosen);
    }

    /** Puts the selected elements below all others, in their order.
     * @return true if the order has changed */
    boolean toBack(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(level, selection);
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        return reorder(level, chosen, others);
    }

    /** Puts each selected element above the next element which is above it and overlaps it, topmost first, so the
     * selected elements keep their order. An element which nothing above it overlaps stays where it is.
     * @return true if the order has changed */
    boolean forward(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection,
                    BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap) {
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        boolean hasChanged = false;
        for (int index = chosen.size() - 1; index >= 0; index--) {
            hasChanged |= stepOver(level, chosen.get(index), identitySet(selection), overlap, 1);
        }
        return hasChanged;
    }

    /** Puts each selected element below the next element which is below it and overlaps it, lowest first.
     * @return true if the order has changed */
    boolean backward(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection,
                     BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap) {
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        boolean hasChanged = false;
        for (AbstractElementModel_V001 element : chosen) {
            hasChanged |= stepOver(level, element, identitySet(selection), overlap, -1);
        }
        return hasChanged;
    }

    private boolean stepOver(List<AbstractElementModel_V001> level, AbstractElementModel_V001 element,
                             Set<AbstractElementModel_V001> selected,
                             BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap, int direction) {
        int from = indexOf(level, element);
        for (int index = from + direction; index >= 0 && index < level.size(); index += direction) {
            AbstractElementModel_V001 neighbor = level.get(index);
            if (!selected.contains(neighbor) && overlap.test(element, neighbor)) {
                level.remove(from);
                level.add(index, element);
                return true;
            }
        }
        return false;
    }

    private int indexOf(List<AbstractElementModel_V001> elements, AbstractElementModel_V001 element) {
        for (int index = 0; index < elements.size(); index++) {
            if (elements.get(index) == element) {
                return index;
            }
        }
        return -1;
    }

    private boolean reorder(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> below,
                            List<AbstractElementModel_V001> above) {
        List<AbstractElementModel_V001> ordered = new ArrayList<>(below);
        ordered.addAll(above);
        if (sameOrder(ordered, level)) {
            return false;
        }
        level.clear();
        level.addAll(ordered);
        return true;
    }

    private boolean sameOrder(List<AbstractElementModel_V001> first, List<AbstractElementModel_V001> second) {
        for (int index = 0; index < first.size(); index++) {
            if (first.get(index) != second.get(index)) {
                return false;
            }
        }
        return true;
    }

    private List<AbstractElementModel_V001> chosen(List<AbstractElementModel_V001> level,
                                                   List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        return level.stream().filter(selected::contains).toList();
    }

    private List<AbstractElementModel_V001> others(List<AbstractElementModel_V001> level,
                                                   List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        return level.stream().filter(element -> !selected.contains(element)).toList();
    }

    private Set<AbstractElementModel_V001> identitySet(List<AbstractElementModel_V001> elements) {
        Set<AbstractElementModel_V001> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(elements);
        return set;
    }
}

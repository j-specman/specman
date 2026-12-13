package classman.sketchdiagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sketchdiagram.model.v001.GroupModel_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** Grouping, ungrouping and the order of the elements of the top level of a sketch. The order is the z-order: what stands
 * later is drawn on top. */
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
    GroupModel_V001 group(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection, String id) {
        if (!canGroup(selection)) {
            return null;
        }
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        GroupModel_V001 group = new GroupModel_V001();
        group.id = id;
        int topmost = 0;
        for (int index = 0; index < model.elements.size(); index++) {
            if (selected.contains(model.elements.get(index))) {
                group.members.add(model.elements.get(index));
                topmost = index;
            }
        }
        model.elements.removeAll(group.members);
        model.elements.add(topmost - group.members.size() + 1, group);
        return group;
    }

    /** Replaces the selected groups by their members, at the place of the group.
     * @return the selection after the groups are gone: their members, and the selected elements which are no groups */
    List<AbstractElementModel_V001> ungroup(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        List<AbstractElementModel_V001> level = new ArrayList<>();
        List<AbstractElementModel_V001> after = new ArrayList<>();
        for (AbstractElementModel_V001 element : model.elements) {
            if (selected.contains(element) && element instanceof GroupModel_V001 group) {
                level.addAll(group.members);
                after.addAll(group.members);
            }
            else {
                level.add(element);
                if (selected.contains(element)) {
                    after.add(element);
                }
            }
        }
        model.elements.clear();
        model.elements.addAll(level);
        return after;
    }

    /** Puts the selected elements on top of all others, in their order.
     * @return true if the order has changed */
    boolean toFront(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(model, selection);
        List<AbstractElementModel_V001> chosen = chosen(model, selection);
        return reorder(model, others, chosen);
    }

    /** Puts the selected elements below all others, in their order.
     * @return true if the order has changed */
    boolean toBack(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(model, selection);
        List<AbstractElementModel_V001> chosen = chosen(model, selection);
        return reorder(model, chosen, others);
    }

    /** Puts each selected element above the next element which is above it and overlaps it, topmost first, so the
     * selected elements keep their order. An element which nothing above it overlaps stays where it is.
     * @return true if the order has changed */
    boolean forward(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection,
                    BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap) {
        List<AbstractElementModel_V001> chosen = chosen(model, selection);
        boolean hasChanged = false;
        for (int index = chosen.size() - 1; index >= 0; index--) {
            hasChanged |= stepOver(model, chosen.get(index), identitySet(selection), overlap, 1);
        }
        return hasChanged;
    }

    /** Puts each selected element below the next element which is below it and overlaps it, lowest first.
     * @return true if the order has changed */
    boolean backward(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> selection,
                     BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap) {
        List<AbstractElementModel_V001> chosen = chosen(model, selection);
        boolean hasChanged = false;
        for (AbstractElementModel_V001 element : chosen) {
            hasChanged |= stepOver(model, element, identitySet(selection), overlap, -1);
        }
        return hasChanged;
    }

    private boolean stepOver(SketchDiagramModel_V001 model, AbstractElementModel_V001 element,
                             Set<AbstractElementModel_V001> selected,
                             BiPredicate<AbstractElementModel_V001, AbstractElementModel_V001> overlap, int direction) {
        int from = indexOf(model.elements, element);
        for (int index = from + direction; index >= 0 && index < model.elements.size(); index += direction) {
            AbstractElementModel_V001 neighbor = model.elements.get(index);
            if (!selected.contains(neighbor) && overlap.test(element, neighbor)) {
                model.elements.remove(from);
                model.elements.add(index, element);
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

    private boolean reorder(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> below,
                            List<AbstractElementModel_V001> above) {
        List<AbstractElementModel_V001> ordered = new ArrayList<>(below);
        ordered.addAll(above);
        if (sameOrder(ordered, model.elements)) {
            return false;
        }
        model.elements.clear();
        model.elements.addAll(ordered);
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

    private List<AbstractElementModel_V001> chosen(SketchDiagramModel_V001 model,
                                                   List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        return model.elements.stream().filter(selected::contains).toList();
    }

    private List<AbstractElementModel_V001> others(SketchDiagramModel_V001 model,
                                                   List<AbstractElementModel_V001> selection) {
        Set<AbstractElementModel_V001> selected = identitySet(selection);
        return model.elements.stream().filter(element -> !selected.contains(element)).toList();
    }

    private Set<AbstractElementModel_V001> identitySet(List<AbstractElementModel_V001> elements) {
        Set<AbstractElementModel_V001> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(elements);
        return set;
    }
}

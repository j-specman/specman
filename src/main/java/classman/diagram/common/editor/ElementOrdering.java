package classman.diagram.common.editor;

import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** The order of the elements of one level of a diagram, given as the list which holds them. The order is the z-order:
 * what stands later is drawn on top. */
public final class ElementOrdering {

    /** Puts the selected elements on top of all others, in their order.
     * @return true if the order has changed */
    public boolean toFront(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(level, selection);
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        return reorder(level, others, chosen);
    }

    /** Puts the selected elements below all others, in their order.
     * @return true if the order has changed */
    public boolean toBack(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection) {
        List<AbstractElementModel_V001> others = others(level, selection);
        List<AbstractElementModel_V001> chosen = chosen(level, selection);
        return reorder(level, chosen, others);
    }

    /** Puts each selected element above the next element which is above it and overlaps it, topmost first, so the
     * selected elements keep their order. An element which nothing above it overlaps stays where it is.
     * @return true if the order has changed */
    public boolean forward(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection,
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
    public boolean backward(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> selection,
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

    /** @return a set which holds the elements, which are the same if they are the same objects */
    public static Set<AbstractElementModel_V001> identitySet(List<AbstractElementModel_V001> elements) {
        Set<AbstractElementModel_V001> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(elements);
        return set;
    }
}

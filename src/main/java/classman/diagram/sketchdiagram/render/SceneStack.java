package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;

import java.util.ArrayList;
import java.util.List;

/** Puts the parts of a sketch on top of each other in the order of its elements. The mark of a change set of an element
 * does not follow that order: it lies above the shapes below the element, so that no background hides it, but below
 * the lines, so that it does not cover the tip of an arrow which ends at the element. A closed line counts as a shape
 * here, because it can have a fill. */
final class SceneStack {
    private final List<AbstractSceneElement> elements = new ArrayList<>();
    /** The place above the last shape which has been put. */
    private int aboveShapes;

    /** Puts a shape, or a closed line, with its mark. */
    void putShape(List<AbstractSceneElement> mark, List<AbstractSceneElement> drawn) {
        putLine(mark, drawn);
        aboveShapes = elements.size();
    }

    /** Puts a line which is not closed, with its mark. */
    void putLine(List<AbstractSceneElement> mark, List<AbstractSceneElement> drawn) {
        elements.addAll(aboveShapes, mark);
        elements.addAll(drawn);
    }

    List<AbstractSceneElement> elements() {
        return elements;
    }
}

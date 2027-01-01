package classman.diagram.common.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Everything which is drawn for a diagram, and the area it covers. */
public class Scene {
    public final List<AbstractSceneElement> elements;
    /** Where the links are, in the order they are drawn: for whoever shows nothing but the picture and lets the user
     * click a link. */
    public final List<LinkArea> linkAreas;
    public final double x;
    public final double y;
    public final double width;
    public final double height;

    public Scene(List<AbstractSceneElement> elements, double x, double y, double width, double height) {
        this(elements, List.of(), x, y, width, height);
    }

    public Scene(List<AbstractSceneElement> elements, List<LinkArea> linkAreas, double x, double y, double width,
                 double height) {
        this.elements = List.copyOf(elements);
        this.linkAreas = List.copyOf(linkAreas);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** @return the elements with some of them replaced, each in the place of the old one in the order of drawing.
     * Elements are found by identity, so pass an IdentityHashMap. */
    public List<AbstractSceneElement> elementsReplacing(Map<AbstractSceneElement, AbstractSceneElement> replacements) {
        List<AbstractSceneElement> replaced = new ArrayList<>();
        for (AbstractSceneElement element : elements) {
            replaced.add(replacements.getOrDefault(element, element));
        }
        return replaced;
    }
}

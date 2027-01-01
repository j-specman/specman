package classman.diagram.common.render;

import java.util.ArrayList;
import java.util.List;

/** A link which is laid out: the box which it takes, and its parts relative to the top left corner of it. The mark of
 * a change is kept apart, because a sketch puts it on another level than the icon and the name. */
public class LinkBoxLayout extends BoxLayout {
    private final List<AbstractSceneElement> mark;
    private final List<AbstractSceneElement> drawn;

    /** @param mark the frame of an added or removed link, empty for any other
     * @param drawn the icon and the name, and what marks the name of a removed link */
    public LinkBoxLayout(double width, double height, List<AbstractSceneElement> mark,
                         List<AbstractSceneElement> drawn, double outset) {
        super(width, height, concat(mark, drawn), outset);
        this.mark = List.copyOf(mark);
        this.drawn = List.copyOf(drawn);
    }

    private static List<AbstractSceneElement> concat(List<AbstractSceneElement> first, List<AbstractSceneElement> second) {
        List<AbstractSceneElement> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    /** The mark of the change, moved so that the top left corner of the link is at the given point. */
    public List<AbstractSceneElement> markAt(double x, double y) {
        return mark.stream().map(element -> element.translated(x, y)).toList();
    }

    /** The icon and the name, moved so that the top left corner of the link is at the given point. */
    public List<AbstractSceneElement> drawnAt(double x, double y) {
        return drawn.stream().map(element -> element.translated(x, y)).toList();
    }
}

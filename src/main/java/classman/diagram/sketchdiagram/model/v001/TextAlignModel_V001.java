package classman.diagram.sketchdiagram.model.v001;

import java.util.Objects;

/** How the text of an element is aligned in both directions, as align(center, middle) says. */
public class TextAlignModel_V001 {
    public final HorizontalAlign_V001 horizontal;
    public final VerticalAlign_V001 vertical;

    public TextAlignModel_V001(HorizontalAlign_V001 horizontal, VerticalAlign_V001 vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TextAlignModel_V001 align && align.horizontal == horizontal && align.vertical == vertical;
    }

    @Override
    public int hashCode() {
        return Objects.hash(horizontal, vertical);
    }
}

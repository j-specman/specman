package classman.sketchdiagram.model.v001;

/** How the text of an element is aligned in both directions, as align(center, middle) says. */
public class TextAlignModel_V001 {
    public final HorizontalAlign_V001 horizontal;
    public final VerticalAlign_V001 vertical;

    public TextAlignModel_V001(HorizontalAlign_V001 horizontal, VerticalAlign_V001 vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
    }
}

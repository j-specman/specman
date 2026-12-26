package classman.diagram.common.render;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A note which is laid out: the box, and where its text is, relative to its top left corner. */
public class NoteBoxLayout extends BoxLayout {
    private final Rectangle2D.Double textArea;

    public NoteBoxLayout(double width, double height, List<AbstractSceneElement> elements, double outset,
                         Rectangle2D.Double textArea) {
        super(width, height, elements, outset);
        this.textArea = textArea;
    }

    /** The area of the text, moved so that the top left corner of the box is at the given point. */
    public Rectangle2D.Double textAreaAt(double x, double y) {
        return new Rectangle2D.Double(textArea.x + x, textArea.y + y, textArea.width, textArea.height);
    }
}

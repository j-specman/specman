package classman.sketchdiagram.render;

import classman.common.render.AbstractSceneElement;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** A laid out box, ellipse or text field: what is drawn for it, and where it is, for whoever has to find it with the mouse. */
public class ShapeLayout {
    public final AbstractShapeModel_V001 shape;
    /** The shape as it is drawn: its place and width, and the height after it grew to hold its text. Without the
     * frame of a change mark. */
    public final Rectangle2D.Double frame;
    public final Rectangle2D.Double textArea;
    /** Where the lines of the text stand inside the text area, as the alignment says: as wide as the text area, as high
     * as the lines (one line for a shape without text). */
    public final Rectangle2D.Double textBlock;
    public final List<AbstractSceneElement> elements;

    public ShapeLayout(AbstractShapeModel_V001 shape, Rectangle2D.Double frame, Rectangle2D.Double textArea,
                       Rectangle2D.Double textBlock, List<AbstractSceneElement> elements) {
        this.shape = shape;
        this.frame = frame;
        this.textArea = textArea;
        this.textBlock = textBlock;
        this.elements = List.copyOf(elements);
    }
}

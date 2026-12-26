package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;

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
    /** The mark of the change set, which lies below the lines and above the shapes which are below this one. */
    public final List<AbstractSceneElement> below;
    /** What is drawn for the shape itself. */
    public final List<AbstractSceneElement> elements;

    public ShapeLayout(AbstractShapeModel_V001 shape, Rectangle2D.Double frame, Rectangle2D.Double textArea,
                       Rectangle2D.Double textBlock, List<AbstractSceneElement> below, List<AbstractSceneElement> elements) {
        this.shape = shape;
        this.frame = frame;
        this.textArea = textArea;
        this.textBlock = textBlock;
        this.below = List.copyOf(below);
        this.elements = List.copyOf(elements);
    }
}

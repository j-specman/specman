package classman.diagram.sketchdiagram.model.v001;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

/** What boxes, ellipses and text fields have in common: a place, a size which is a minimum, and a text with its look. */
public abstract class AbstractShapeModel_V001 extends AbstractDiagramElementModel_V001 {
    /** The top left corner in the pixels of the diagram. */
    public int x;
    public int y;
    public int width;
    /** The minimum height, null if the text alone decides about it. */
    public Integer height;
    /** Null if the element has no text. Line breaks are real newline characters, not the two characters \n. */
    public String text;
    /** Null if no change set changed the text. */
    public TextChangeModel_V001 textChange;
    /** Null for the alignment which the kind of the element has by default. */
    public TextAlignModel_V001 align;
    public boolean bold;
    public boolean italic;

    protected AbstractShapeModel_V001(int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }
}

package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;

/** Where an operand of a fragment is: its part of the box, and where its guard text stands. */
public class OperandArea {
    public final OperandModel_V001 operand;
    /** The operand box: as wide as the fragment, from its top to where the next operand starts. */
    public final Rectangle2D.Double box;
    /** The y where the events of the operand may start: the bottom of the header row of its guard, in the first operand
     * of the pentagon. */
    public final double contentTop;
    /** Where the text of the guard in its square brackets stands, null if the operand has no guard. */
    public final Rectangle2D.Double guardArea;
    /** Where the text between the square brackets of the guard stands, or would stand if the operand had one. */
    public final Rectangle2D.Double guardTextArea;

    public OperandArea(OperandModel_V001 operand, Rectangle2D.Double box, double contentTop,
                       Rectangle2D.Double guardArea,
                       Rectangle2D.Double guardTextArea) {
        this.operand = operand;
        this.box = box;
        this.contentTop = contentTop;
        this.guardArea = guardArea;
        this.guardTextArea = guardTextArea;
    }
}

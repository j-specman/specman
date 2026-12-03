package classman.sequencediagram.render;

import classman.sequencediagram.model.v001.OperandModel_V001;

import java.awt.geom.Rectangle2D;

/** Where an operand of a fragment is: its part of the box, and where its guard text stands. */
public class OperandArea {
    public final OperandModel_V001 operand;
    /** The operand box: as wide as the fragment, from its top to where the next operand starts. */
    public final Rectangle2D.Double box;
    /** Where the text of the guard in its square brackets stands, null if the operand has no guard. */
    public final Rectangle2D.Double guardArea;

    public OperandArea(OperandModel_V001 operand, Rectangle2D.Double box, Rectangle2D.Double guardArea) {
        this.operand = operand;
        this.box = box;
        this.guardArea = guardArea;
    }
}

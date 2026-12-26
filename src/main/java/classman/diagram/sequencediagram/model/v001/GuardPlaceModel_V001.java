package classman.diagram.sequencediagram.model.v001;

/** Where the user has put the guard of an operand: relative to the operand box, so that it follows the box when it
 * grows. It says where the top left corner of the text stands. Moving a guard is no change which a change set tracks. */
public class GuardPlaceModel_V001 {
    /** The percent of the width of the operand box from its left side. */
    public final int xPercent;
    /** The percent of the height of the operand box from its top. */
    public final int yPercent;

    public GuardPlaceModel_V001(int xPercent, int yPercent) {
        this.xPercent = xPercent;
        this.yPercent = yPercent;
    }
}

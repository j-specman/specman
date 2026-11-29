package classman.classdiagram.render;

/** The measures and colors which only the class diagram needs. What every form shares is in DiagramStyle. */
public final class ClassDiagramStyle {
    /** The space between two classes or notes which the layout stacks. */
    public static final double STACK_GAP = 40;
    /** The width which a class or note gets while the editor creates it, so that the field for its text fits into the box. */
    public static final int NEW_BOX_WIDTH = 140;

    /** Length and half width of the marks at the ends of a relation. */
    public static final double DIAMOND_LENGTH = 14;
    public static final double DIAMOND_HALF_WIDTH = 4;
    public static final double TRIANGLE_LENGTH = 14;
    public static final double TRIANGLE_HALF_WIDTH = 7;
    /** The distances of the texts of a relation from its line, and of its multiplicities from the box which the line
     * starts at, along the line and, where the line runs up or down, above or below the box. */
    public static final double MULTIPLICITY_SIDE_GAP = 8;
    public static final double MULTIPLICITY_ALONG_GAP = 6;
    public static final double MULTIPLICITY_BORDER_GAP = 5;
    public static final double LABEL_GAP = 6;
    /** How far a text which the user has moved may stand from its line before the editor shows a thin dashed line which joins it to it while the relation is selected. */
    public static final double TEXT_LEADER_DISTANCE = 30;
    /** The texts whose size gives the editor the size of the places where a relation could get a label or a
     * multiplicity. They are not shown. */
    public static final String LABEL_PLACEHOLDER = "label";
    public static final String MULTIPLICITY_PLACEHOLDER = "0..*";
    /** How far the double click area of a short text of a relation reaches around the text. */
    public static final double TEXT_HIT_PADDING = 3;
    /** The space between the text of an attribute and the end of a note line which is attached to it. */
    public static final double ATTRIBUTE_ATTACH_GAP = 2;
    /** How far the loop of a relation from a class to itself reaches out of the class. */
    public static final double LOOP_SIZE = 20;

    public static final String CLASS_FILL = "#f2e9c4";
    /** The room which a line keeps free on each side of the line crossing over it, see {@link CrossingGaps}. */
    public static final double CROSSING_GAP = 2;
    /** The width of the line of a selected relation. */
    public static final double SELECTED_LINE_WIDTH = 2.5;

    private ClassDiagramStyle() {
    }
}

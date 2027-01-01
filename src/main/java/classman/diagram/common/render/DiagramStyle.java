package classman.diagram.common.render;

/** The measures and colors which every kind of diagram shares: lines, texts, and the look of the change marks. What
 * only one form needs is in the style class of that form, see ClassDiagramStyle and SequenceDiagramStyle. Fonts are
 * the business of the TextMeasurer. */
public final class DiagramStyle {
    /** The space between the text of a box and its border. */
    public static final double PADDING_X = 6;
    public static final double PADDING_Y = 4;
    /** The size of the icon of a link. */
    public static final double LINK_ICON_SIZE = 32;
    /** The space between the border of a link and its icon and name. */
    public static final double LINK_PADDING = 4;
    /** The air which the end of an anchor line keeps from the icon and from the name of a link. */
    public static final double LINK_HULL_MARGIN = LINK_PADDING / 2;
    /** The space between the icon of a link and its name. */
    public static final double LINK_ICON_GAP = 2;
    /** The name of a link is wrapped at this width, and a word which is wider is cut off. */
    public static final double LINK_NAME_WIDTH = 140;
    /** A name with more lines than this is cut off after the last of them. */
    public static final int LINK_NAME_MAX_LINES = 3;
    public static final String ELLIPSIS = "…";
    /** The width which a class or note gets while the editor creates it, so that the field for its text fits into the box. */
    public static final int NEW_BOX_WIDTH = 140;
    /** The width of the line of a selected relation or anchor line. */
    public static final double SELECTED_LINE_WIDTH = 2.5;
    /** How far a text which the user has moved may stand from its line before the editor shows a thin dashed line which
     * joins it to it while the relation or message is selected. */
    public static final double TEXT_LEADER_DISTANCE = 30;
    /** The least width of a box which a text decides about. */
    public static final double MIN_BOX_WIDTH = 40;
    /** The size of the folded corner of a note. */
    public static final double NOTE_FOLD = 10;
    /** The space between the text of a note and its right border: the fold plus the usual padding, so the text keeps clear of the fold. */
    public static final double NOTE_RIGHT_PADDING = NOTE_FOLD + PADDING_X;
    /** A note without width wraps its text when it would be wider than this. */
    public static final double NOTE_MAX_AUTO_WIDTH = 240;
    public static final String NOTE_FILL = "#c0e8f9";
    /** The space between a name and the icon of its stereotype. */
    public static final double STEREOTYPE_ICON_GAP = 4;

    /** Length and half width of the arrowhead at the end of a line. */
    public static final double ARROW_LENGTH = 12;
    public static final double ARROW_HALF_WIDTH = 5;

    /** The font size of the texts, unless a form asks for another. */
    public static final int FONT_SIZE = 12;
    /** The empty space around the scene in an SVG. */
    public static final double SVG_MARGIN = 10;

    /** The color of a text which has none of its own. */
    public static final String TEXT_COLOR = "#000000";
    public static final String STROKE = "#000000";
    public static final String WHITE = "#ffffff";
    public static final double STROKE_WIDTH = 1;
    /** The pattern of a dashed line: this many pixels of line, then this many of gap. */
    public static final int DASH_LENGTH = 5;
    public static final int DASH_GAP = 4;
    /** A dotted line has dots as long as the line is wide, but not shorter than this. */
    public static final double MIN_DOT_LENGTH = 1.5;
    /** The gap between two dots, as multiple of the length of a dot. */
    public static final int DOT_GAP_FACTOR = 2;
    /** The miter limit of an SVG stroke by default, painters follow it so corners look the same. */
    public static final float MITER_LIMIT = 4;

    // ---- change marks ----

    /** The width of the stroke which makes the frame of an added or removed box, half of it shows outside. */
    public static final double FRAME_STROKE_WIDTH = 12;
    /** How far the frame of an added or removed box reaches out of the box. */
    public static final double FRAME_REACH = FRAME_STROKE_WIDTH / 2;
    /** The width which the strokes of the change marks keep at least on the screen, in device pixels, when the diagram
     * is painted so small that their own width would vanish. For a frame only half of it shows outside the box. */
    public static final double MIN_VISIBLE_STROKE = 6;
    /** The size which the strong highlight of a changed text keeps at least on the screen, in device pixels, in height
     * and width. It grows around its center, over the text and beyond it, so that a change stays noticeable. */
    public static final double MIN_VISIBLE_HIGHLIGHT = 8;
    /** The width of the line which is drawn under an added or removed relation or message. */
    public static final double RELATION_HIGHLIGHT_WIDTH = 9;
    /** How far the highlight of a changed text reaches out of the text to the left and right. */
    public static final double HIGHLIGHT_MARGIN = 2;
    /** Texts shorter than this are marked as a whole when they changed, a difference in a short text is no news. */
    public static final int DIFF_MIN_TEXT_LENGTH = 12;
    /** Marked passages of a changed text which are at most this many characters apart are marked as one. */
    public static final int DIFF_MERGE_GAP = 3;
    /** A changed text with more separate marked passages than this gets the closest ones joined into one. */
    public static final int DIFF_MAX_RUNS = 8;
    /** If the marked passages of a changed text cover more of it than this share, it is marked as a whole. */
    public static final double DIFF_WHOLE_SHARE = 0.8;
    /** The share of white in the pale variant of a change color. */
    public static final double PALE_SHARE = 0.6;
    /** The share of white which veils the fill of a removed box. */
    public static final double VEIL_SHARE = 0.5;
    public static final String VEILED_TEXT = "#9a9a9a";
    /** The text of a removed box name, which has the strong color of the change set behind it: darker than the other
     * veiled texts, which would hardly show on that color. */
    public static final String VEILED_MARKED_TEXT = "#505050";
    public static final String VEILED_STROKE = "#a0a0a0";
    /** The line of a removed relation: darker than the border of a removed box, because it lies on its colored band. */
    public static final String VEILED_LINE = "#7a7a7a";
    public static final String STRIKE_COLOR = "#444444";
    public static final double STRIKE_WIDTH = 1.2;
    /** Where the strike through line stands: this part of the ascent above the baseline. */
    public static final double STRIKE_HEIGHT_PART = 0.35;
    /** Half the size of the cross on a removed relation. */
    public static final double CROSS_HALF_SIZE = 5;
    /** The color of a change set which the host application doesn't know. */
    public static final String UNKNOWN_CHANGE_COLOR = "#c8c8c8";

    private DiagramStyle() {
    }
}

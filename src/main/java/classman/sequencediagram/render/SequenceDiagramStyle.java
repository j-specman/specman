package classman.sequencediagram.render;

import static classman.common.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.common.render.DiagramStyle.FRAME_REACH;
import static classman.common.render.DiagramStyle.PADDING_Y;
import static classman.common.render.DiagramStyle.PALE_SHARE;
import static classman.common.render.DiagramStyle.WHITE;

/** The measures and colors which only the sequence diagram needs. What every form shares is in DiagramStyle. */
final class SequenceDiagramStyle {
    /** The fill of a lifeline head. It is the same color as the fill of a class, which a lifeline stands for, but it is
     * the choice of this form. */
    static final String HEAD_FILL = "#f2e9c4";
    /** The width of a lifeline head which has short texts. */
    static final double MIN_HEAD_WIDTH = 80;
    /** The space between the text of a head and its left and right border. */
    static final double HEAD_PADDING_X = 12;
    /** The space between the right side of a lifeline head and the left side of the next one which has no position. */
    static final double LIFELINE_GAP = 60;
    /** The width of the bar of an activation. */
    static final double ACTIVATION_WIDTH = 2 * ARROW_HALF_WIDTH;
    /** How far a bar reaches above the arrow which starts it: just a little. */
    static final double ACTIVATION_OVERHANG_TOP = ARROW_HALF_WIDTH;
    /** How far a bar reaches below the arrow which ends it: just a little, like above. */
    static final double ACTIVATION_OVERHANG_BOTTOM = ARROW_HALF_WIDTH;
    /** The least height of a bar. A bar which starts and ends at one arrow, as the editor makes it, has this height, so
     * that the user can grip it and stretch it. */
    static final double ACTIVATION_MIN_HEIGHT = 3 * ACTIVATION_WIDTH;

    /** The space between the bottom of the heads and the text of the first message. */
    static final double FIRST_MESSAGE_GAP = 10;
    /** The space between the baseline of the text of a message and its arrow. */
    static final double TEXT_ARROW_GAP = 4;
    /** The space between an arrow and the text of the next message. With one-line texts (about 15 high) the short bars of
     * two rows are then about a text line apart: the rows are this gap plus line plus TEXT_ARROW_GAP apart, a short bar
     * is ACTIVATION_MIN_HEIGHT high and starts ACTIVATION_OVERHANG_TOP above its arrow. */
    static final double MESSAGE_GAP = ACTIVATION_MIN_HEIGHT - ACTIVATION_OVERHANG_TOP;
    /** The least space between an arrow and the text of the next message, when the user has put that message there: the
     * messages only mustn't touch. Messages which flow stand {@link #MESSAGE_GAP} apart. */
    static final double ROW_CLEARANCE = TEXT_ARROW_GAP;
    /** How far a lifeline reaches below its last arrow, or below its lowest bar if that is lower. */
    static final double LIFELINE_TAIL = 30;

    /** The x distance between a lifeline and the dot of a lost or found message which has no position of its own. */
    static final double OPEN_END_DISTANCE = LIFELINE_GAP / 2;
    /** The radius of the dot of a lost or found message. */
    static final double OPEN_END_RADIUS = ARROW_HALF_WIDTH;
    /** Half the width and height of the X at the end of a lifeline. */
    static final double END_CROSS_HALF = 2 * ARROW_HALF_WIDTH;

    /** How far a bar which overlaps another one of its lifeline stands right of it. */
    static final double ACTIVATION_NESTING_SHIFT = ACTIVATION_WIDTH / 2;
    /** The fill of the bar of an activation, the same as that of a lifeline head. */
    static final String ACTIVATION_FILL = HEAD_FILL;

    /** How far the loop of a message from a lifeline to itself reaches right of the bars it leaves and meets. */
    static final double SELF_LOOP_REACH = 3 * ACTIVATION_WIDTH;
    /** How far the arrow of such a message comes back below the one which leaves it. A bar which a synchronous one starts
     * reaches {@link #ACTIVATION_OVERHANG_TOP} above this arrow. */
    static final double SELF_LOOP_HEIGHT = 2 * ACTIVATION_WIDTH;

    /** The width of the place for the text of a message which has none, which the editor shows to type it into. */
    static final double EMPTY_TEXT_WIDTH = 80;

    /** The height of the figure of an actor, from the top of its head to the soles of its feet. */
    static final double ACTOR_FIGURE_HEIGHT = 48;
    /** The radius of the round head of the figure. */
    static final double ACTOR_HEAD_RADIUS = 7;
    /** How far the arms, and the feet too, reach to each side of the middle of the figure. */
    static final double ACTOR_ARM_REACH = 12;
    /** The space between the figure and the texts below it. */
    static final double ACTOR_TEXT_GAP = PADDING_Y;

    /** The space between everything else and the column of the notes which have no position. */
    static final double NOTE_COLUMN_GAP = LIFELINE_GAP;
    /** The space between two notes of that column. */
    static final double NOTE_STACK_GAP = 2 * MESSAGE_GAP;

    /** The least space between the heads of two lifelines, so that the frames of two added or removed ones, which reach
     * out of the head each, don't overlap. */
    static final double MIN_HEAD_DISTANCE = 2 * FRAME_REACH;

    /** How far the box of a fragment reaches out on each side beyond what it encloses: far enough to clear the bars of
     * the lifelines, and the box of a fragment inside of it stands this far inside. */
    static final double FRAGMENT_INSET = 2 * ACTIVATION_WIDTH;
    /** How far the bottom of an operand stands below the row after its last event, where a short bar of the last message
     * ends: half an inset. */
    static final double OPERAND_BOTTOM_GAP = FRAGMENT_INSET / 2;
    /** How far the top of a fragment stands below the row of the message before it, where a short bar of that message ends:
     * as far as an operand ends below its last row. */
    static final double FRAGMENT_TOP_GAP = OPERAND_BOTTOM_GAP;
    /** The slanted corner at the bottom right of the pentagon which shows the operator of a fragment. */
    static final double PENTAGON_SLANT = ARROW_HALF_WIDTH;
    /** The glass over what a removed fragment or operand holds: white as opaque as the share of white in a pale variant of
     * a change color, so everything below looks washed out. */
    static final String REMOVED_GLASS = WHITE + String.format("%02x", Math.round(255 * PALE_SHARE));

    private SequenceDiagramStyle() {
    }
}

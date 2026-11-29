package classman.sequencediagram.render;

import static classman.common.render.DiagramStyle.FRAME_REACH;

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
    /** The space between the bottom of the heads and the text of the first message. */
    static final double FIRST_MESSAGE_GAP = 10;
    /** The space between the baseline of the text of a message and its arrow. */
    static final double TEXT_ARROW_GAP = 4;
    /** The space between an arrow and the text of the next message. */
    static final double MESSAGE_GAP = 14;
    /** How far a lifeline reaches below its last arrow. */
    static final double LIFELINE_TAIL = 30;

    /** The width of the place for the text of a message which has none, which the editor shows to type it into. */
    static final double EMPTY_TEXT_WIDTH = 80;

    /** The least space between the heads of two lifelines, so that the frames of two added or removed ones, which reach
     * out of the head each, don't overlap. */
    static final double MIN_HEAD_DISTANCE = 2 * FRAME_REACH;

    private SequenceDiagramStyle() {
    }
}

package classman.sequencediagram.model.v001.rules;

/** The rules of a sequence diagram which {@link SequenceRuleChecker_V001} checks. Integrity rules must hold for the diagram
 * to be laid out at all, the others are the basic rules of the editor specification: a diagram which breaks them can still
 * be drawn, but the editor doesn't let the user make it so. */
public enum SequenceRule_V001 {
    /** A message from a lifeline to itself of a kind which can't be one. */
    SELF_MESSAGE_KIND(true),
    /** A message names an activation at an end which has none: a lost or found dot, the end of a create or a delete. */
    ACTIVATION_AT_END_WITHOUT_ACTIVATION(true),
    /** A message names an activation which the diagram doesn't have. */
    ACTIVATION_UNKNOWN(true),
    /** A message names an activation which stands on another lifeline than that end of the message. */
    ACTIVATION_ON_OTHER_LIFELINE(true),
    /** A fragment covers a lifeline which the diagram doesn't have. */
    COVERED_LIFELINE_UNKNOWN(true),
    /** A create must be the first message which touches its lifeline. */
    CREATE_NOT_FIRST(true),
    /** A delete or destroy must be the last event which touches its lifeline. */
    TOUCH_AFTER_END(true),
    /** A message hangs at an activation after the return which ends it. */
    MESSAGE_AFTER_RETURN(false),
    /** An activation has more than one outgoing return. */
    SECOND_RETURN(false),
    /** A fragment has no operand. */
    FRAGMENT_WITHOUT_OPERAND(false),
    /** A message or destroy inside of a fragment touches a lifeline which the fragment doesn't cover. */
    LIFELINE_OUTSIDE_OF_FRAGMENT(false),
    /** A fragment inside of another one covers a lifeline which the outer one doesn't cover. */
    INNER_FRAGMENT_OUTSIDE(false);

    /** True for a rule which must hold for the diagram to be laid out. */
    public final boolean isIntegrity;

    SequenceRule_V001(boolean isIntegrity) {
        this.isIntegrity = isIntegrity;
    }
}

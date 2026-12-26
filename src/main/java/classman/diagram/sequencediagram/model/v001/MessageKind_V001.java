package classman.diagram.sequencediagram.model.v001;

/** The kinds of arrows between two lifelines. */
public enum MessageKind_V001 {
    /** A synchronous call: solid line, filled arrowhead. */
    MESSAGE("message"),
    /** An asynchronous message: solid line, open arrowhead. */
    ASYNC("async"),
    /** The answer to a call: dashed line, open arrowhead. */
    RETURN("return"),
    /** The construction of a lifeline: dashed line, open arrowhead, ends at the head of the lifeline it creates. */
    CREATE("create"),
    /** The destruction of a lifeline: solid line, filled arrowhead, ends in an X on the target, where the lifeline ends. */
    DELETE("delete");

    /** The word the text format uses. */
    public final String keyword;

    MessageKind_V001(String keyword) {
        this.keyword = keyword;
    }

    /** @return true if a message of this kind is complete without a text: the arrow of a construction or destruction says enough */
    public boolean canHaveNoText() {
        return this == CREATE || this == DELETE;
    }

    /** @return true if a message of this kind may leave a lifeline and come back to it: a call or an asynchronous message */
    public boolean canBeSelfMessage() {
        return this == MESSAGE || this == ASYNC;
    }

    /** @return true if the arrow of this kind ends at the middle of the head or the end of a lifeline, where no bar stands */
    public boolean endsAtMiddleOfLifeline() {
        return this == CREATE || this == DELETE;
    }
}

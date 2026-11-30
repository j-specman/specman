package classman.sequencediagram.model.v001;

/** The kinds of arrows between two lifelines. */
public enum MessageKind_V001 {
    /** A synchronous call: solid line, filled arrowhead. */
    MESSAGE("message"),
    /** An asynchronous message: solid line, open arrowhead. */
    ASYNC("async"),
    /** The answer to a call: dashed line, open arrowhead. */
    RETURN("return");

    /** The word the text format uses. */
    public final String keyword;

    MessageKind_V001(String keyword) {
        this.keyword = keyword;
    }
}

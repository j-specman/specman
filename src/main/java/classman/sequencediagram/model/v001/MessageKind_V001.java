package classman.sequencediagram.model.v001;

/** The kinds of arrows between two lifelines. */
public enum MessageKind_V001 {
    MESSAGE("message"),
    RETURN("return");

    /** The word the text format uses. */
    public final String keyword;

    MessageKind_V001(String keyword) {
        this.keyword = keyword;
    }
}

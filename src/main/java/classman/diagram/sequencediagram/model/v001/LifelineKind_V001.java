package classman.diagram.sequencediagram.model.v001;

/** What a lifeline looks like: a box, or a figure for a person or another system which acts. */
public enum LifelineKind_V001 {
    LIFELINE("lifeline"),
    ACTOR("actor");

    /** The word the text format uses. */
    public final String keyword;

    LifelineKind_V001(String keyword) {
        this.keyword = keyword;
    }
}

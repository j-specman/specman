package classman.diagram.common.model.v001.change;

/** An element of a diagram which can have a stereotype, with the name the user knows it by. */
public final class StereotypeBearer_V001 {
    /** What the user calls this kind of element, null if it is what the form of the diagram usually has stereotypes on. */
    public final String word;
    public final String name;
    public final StereotypeSlot_V001 stereotype;

    public StereotypeBearer_V001(String name, StereotypeSlot_V001 stereotype) {
        this(null, name, stereotype);
    }

    /** @param word what the user calls this kind of element, like fragment, where it differs from the usual one */
    public StereotypeBearer_V001(String word, String name, StereotypeSlot_V001 stereotype) {
        this.word = word;
        this.name = name;
        this.stereotype = stereotype;
    }
}

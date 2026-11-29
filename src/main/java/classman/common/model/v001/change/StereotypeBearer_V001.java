package classman.common.model.v001.change;

/** An element of a diagram which can have a stereotype, with the name the user knows it by. */
public final class StereotypeBearer_V001 {
    public final String name;
    public final StereotypeSlot_V001 stereotype;

    public StereotypeBearer_V001(String name, StereotypeSlot_V001 stereotype) {
        this.name = name;
        this.stereotype = stereotype;
    }
}

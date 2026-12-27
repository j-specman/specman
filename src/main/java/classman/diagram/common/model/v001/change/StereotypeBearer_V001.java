package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.TaggedValueModel_V001;

import java.util.List;

/** An element of a diagram which can have a stereotype, with the name the user knows it by. */
public final class StereotypeBearer_V001 {
    /** What the user calls this kind of element, null if it is what the form of the diagram usually has stereotypes on. */
    public final String word;
    public final String name;
    public final StereotypeSlot_V001 stereotype;
    /** The tagged values of the element, empty if it can't have any. */
    public final List<TaggedValueModel_V001> taggedValues;

    public StereotypeBearer_V001(String name, StereotypeSlot_V001 stereotype) {
        this(null, name, stereotype, List.of());
    }

    /** @param word what the user calls this kind of element, like fragment, where it differs from the usual one */
    public StereotypeBearer_V001(String word, String name, StereotypeSlot_V001 stereotype) {
        this(word, name, stereotype, List.of());
    }

    /** @param taggedValues the list of tagged values of the element itself, which can be changed */
    public StereotypeBearer_V001(String name, StereotypeSlot_V001 stereotype, List<TaggedValueModel_V001> taggedValues) {
        this(null, name, stereotype, taggedValues);
    }

    private StereotypeBearer_V001(String word, String name, StereotypeSlot_V001 stereotype,
                                  List<TaggedValueModel_V001> taggedValues) {
        this.word = word;
        this.name = name;
        this.stereotype = stereotype;
        this.taggedValues = taggedValues;
    }
}

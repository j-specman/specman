package classman.diagram.common.model.v001.change;

import classman.model.v001.shared.ChangeModel_V001;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The stereotype of an element of a diagram together with everything which belongs to it: the text with the mark of a
 * changed text, the mark of an added or removed stereotype, and its ID. Every diagram kind which has stereotypes tells
 * where it keeps them, so that they are changed in one place.
 */
public final class StereotypeSlot_V001 {
    private final TextSlot_V001 text;
    private final Supplier<ChangeModel_V001> elementChangeGetter;
    private final Consumer<ChangeModel_V001> elementChangeSetter;
    private final Supplier<String> idGetter;
    private final Consumer<String> idSetter;

    /** @param text the optional text slot of the stereotype, with its text mark */
    public StereotypeSlot_V001(TextSlot_V001 text, Supplier<ChangeModel_V001> elementChangeGetter,
                               Consumer<ChangeModel_V001> elementChangeSetter, Supplier<String> idGetter,
                               Consumer<String> idSetter) {
        this.text = text;
        this.elementChangeGetter = elementChangeGetter;
        this.elementChangeSetter = elementChangeSetter;
        this.idGetter = idGetter;
        this.idSetter = idSetter;
    }

    public TextSlot_V001 textSlot() {
        return text;
    }

    /** @return the ID of the stereotype of a profile which the stereotype stands for, null if it has none */
    public String id() {
        return idGetter.get();
    }

    public void setId(String id) {
        idSetter.accept(id);
    }

    /** Null if there is no stereotype. */
    public String text() {
        return text.text();
    }

    public void setText(String newText) {
        text.setText(newText);
    }

    /** Null if no change set added or removed the stereotype. */
    public ChangeModel_V001 elementChange() {
        return elementChangeGetter.get();
    }

    public void setElementChange(ChangeModel_V001 change) {
        elementChangeSetter.accept(change);
    }

    /** Takes the stereotype away with everything which belongs to it. */
    public void clear() {
        text.setText(null);
        text.setMark(null);
        setId(null);
        elementChangeSetter.accept(null);
    }
}

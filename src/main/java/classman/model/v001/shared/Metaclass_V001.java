package classman.model.v001.shared;

import java.util.Arrays;

/** What a stereotype of the profile applies to: a metaclass of UML, as far as elements of Classman can carry a stereotype.
 * A stereotype applies to the metaclass and to everything below it, so Element is for all. */
public enum Metaclass_V001 {
    ELEMENT("Element", null),
    CLASSIFIER("Classifier", ELEMENT),
    CLASS("Class", CLASSIFIER),
    INTERFACE("Interface", CLASSIFIER),
    ENUMERATION("Enumeration", CLASSIFIER),
    LIFELINE("Lifeline", ELEMENT),
    COMBINED_FRAGMENT("CombinedFragment", ELEMENT),
    /** Not in UML: a stereotype for it is only a picture which sketches offer, no element carries it. */
    SKETCH_ICON("SketchIcon", ELEMENT);

    /** The name in the file and for the user, the one of the metaclass in UML. */
    public final String umlName;
    /** Null for Element, the root. */
    public final Metaclass_V001 parent;

    Metaclass_V001(String umlName, Metaclass_V001 parent) {
        this.umlName = umlName;
        this.parent = parent;
    }

    /** @return the metaclass of a box of the kind */
    public static Metaclass_V001 of(ClassKind_V001 kind) {
        return switch (kind) {
            case CLASS -> CLASS;
            case INTERFACE -> INTERFACE;
            case ENUM -> ENUMERATION;
        };
    }

    /** @return the metaclass with the name, null if there is none */
    public static Metaclass_V001 ofUmlName(String umlName) {
        return Arrays.stream(values()).filter(metaclass -> metaclass.umlName.equals(umlName)).findFirst().orElse(null);
    }

    /** @return true if a stereotype which applies to this metaclass can be given to an element of the other one: the
     * other one is this metaclass or lies below it */
    public boolean covers(Metaclass_V001 other) {
        for (Metaclass_V001 metaclass = other; metaclass != null; metaclass = metaclass.parent) {
            if (metaclass == this) {
                return true;
            }
        }
        return false;
    }
}

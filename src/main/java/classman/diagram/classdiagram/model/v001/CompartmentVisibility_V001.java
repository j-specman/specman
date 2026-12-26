package classman.diagram.classdiagram.model.v001;

import classman.model.v001.shared.ClassKind_V001;

/**
 * Whether a compartment of a class box is shown. {@link #AUTOMATIC} shows it if it has anything to show and is the
 * state of a box whose source says nothing about it; the other two say the user's choice.
 */
public enum CompartmentVisibility_V001 {
    AUTOMATIC,
    SHOWN,
    HIDDEN;

    /** @return the visibility of the method compartment of a box which is created: a class and an enum start without
     * methods and so without the compartment, for an interface the methods are all it has */
    public static CompartmentVisibility_V001 initialMethodsVisibility(ClassKind_V001 kind) {
        return kind == ClassKind_V001.INTERFACE ? SHOWN : AUTOMATIC;
    }
}

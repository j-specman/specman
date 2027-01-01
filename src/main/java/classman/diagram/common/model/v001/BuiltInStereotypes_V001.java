package classman.diagram.common.model.v001;

import java.util.List;

/**
 * The stereotypes of links to diagrams. They are built in: not in the profile, no ID, the user can't change or create
 * them. Their names are the keywords of the kinds of diagram, and they say what kind the target is, so that whoever
 * draws the link doesn't have to look into the model to know the icon.
 */
public final class BuiltInStereotypes_V001 {
    public static final String CLASS_DIAGRAM = "classdiagram";
    public static final String SEQUENCE_DIAGRAM = "sequencediagram";
    public static final String SKETCH_DIAGRAM = "sketchdiagram";

    private static final List<String> NAMES = List.of(CLASS_DIAGRAM, SEQUENCE_DIAGRAM, SKETCH_DIAGRAM);

    private BuiltInStereotypes_V001() {
    }

    public static List<String> names() {
        return NAMES;
    }

    public static boolean isBuiltIn(String stereotypeName) {
        return NAMES.contains(stereotypeName);
    }
}

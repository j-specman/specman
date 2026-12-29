package classman.diagram.sketchdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.model.v001.change.StereotypeBearer_V001;
import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.common.model.v001.change.TextSlot_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.model.v001.shared.Metaclass_V001;
import classman.model.v001.shared.StereotypeReference_V001;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The configurations of the host which the icons of a sketch diagram name. A sketch has no stereotypes, so nothing is
 * taken away when a configuration goes: an icon stays and shows the picture which says that its configuration is missing.
 * An icon is known by its place. For the translation between the names of the editor and the IDs of a model file an icon
 * counts as a bearer of a stereotype, whose text is the reference to the name of the icon, see {@link #slotOf}.
 */
public class SketchStereotypeReferences_V001 extends AbstractStereotypeReferences_V001<SketchDiagramModel_V001> {
    private final SketchSourceRewriter_V001 reader = new SketchSourceRewriter_V001();

    public SketchStereotypeReferences_V001() {
        super(new SketchSourceRewriter_V001());
    }

    @Override
    protected List<StereotypeBearer_V001> bearersIn(SketchDiagramModel_V001 model) {
        return iconsIn(model).stream().map(icon -> new StereotypeBearer_V001(Metaclass_V001.SKETCH_ICON, "icon at",
            "(" + icon.x + ", " + icon.y + ")", slotOf(icon))).toList();
    }

    /** The stereotype of an icon: its text is the reference to the name of the icon, <code>:calendar</code>, so that the
     * translation treats it like the stereotype of a lifeline. Setting the text sets the name without the prefix. An icon
     * has no change mark for its stereotype: the name of the icon is what the icon is. */
    private static StereotypeSlot_V001 slotOf(IconModel_V001 icon) {
        TextSlot_V001 text = TextSlot_V001.optional(() -> StereotypeReference_V001.textOf(icon.iconName),
            newText -> icon.iconName = nameOf(newText), () -> null, mark -> { });
        return new StereotypeSlot_V001(text, () -> null, change -> { }, () -> icon.stereotypeId,
            id -> icon.stereotypeId = id);
    }

    private static String nameOf(String text) {
        if (text == null) {
            return "";
        }
        return StereotypeReference_V001.isReference(text) ? StereotypeReference_V001.nameOf(text) : text;
    }

    @Override
    public Set<String> configsUsedIn(String source) {
        Set<String> names = new LinkedHashSet<>();
        iconsIn(source).forEach(icon -> names.add(icon.iconName));
        return names;
    }

    @Override
    public List<String> usersOf(String source, String configName) {
        return iconsIn(source).stream().filter(icon -> icon.iconName.equals(configName))
            .map(SketchStereotypeReferences_V001::describe).toList();
    }

    @Override
    public List<String> describedUsersOf(String source, String configName) {
        return usersOf(source, configName);
    }

    /** A configuration which goes leaves the icons as they are. */
    @Override
    public String withoutConfigs(String source, Collection<String> configNames) {
        return source;
    }

    /** An icon stays when its stereotype is deleted and shows the name which it had. A stereotype which is created later
     * under that name has another ID, so the name is all which can bring the icon back. */
    @Override
    public boolean dropsIdOfUnknownStereotype() {
        return true;
    }

    @Override
    public String elementWord() {
        return "icon";
    }

    private List<IconModel_V001> iconsIn(String source) {
        SketchDiagramModel_V001 model = reader.read(source);
        return model == null ? List.of() : iconsIn(model);
    }

    private static List<IconModel_V001> iconsIn(SketchDiagramModel_V001 model) {
        return model.allElements().stream().filter(IconModel_V001.class::isInstance).map(IconModel_V001.class::cast).toList();
    }

    private static String describe(IconModel_V001 icon) {
        return "icon at (" + icon.x + ", " + icon.y + ")";
    }
}

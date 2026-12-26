package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.AbstractStereotypeReferences_V001;
import classman.diagram.common.model.v001.change.StereotypeBearer_V001;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The configurations of the host which the icons of a sketch diagram name. A sketch has no stereotypes, so nothing is
 * taken away when a configuration goes: an icon stays and shows the picture which says that its configuration is missing.
 * An icon is known by its place.
 */
public class SketchStereotypeReferences_V001 extends AbstractStereotypeReferences_V001<SketchDiagramModel_V001> {
    private final SketchSourceRewriter_V001 reader = new SketchSourceRewriter_V001();

    public SketchStereotypeReferences_V001() {
        super(new SketchSourceRewriter_V001());
    }

    @Override
    protected List<StereotypeBearer_V001> bearersIn(SketchDiagramModel_V001 model) {
        return List.of();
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

    @Override
    public String elementWord() {
        return "icon";
    }

    private List<IconModel_V001> iconsIn(String source) {
        SketchDiagramModel_V001 model = reader.read(source);
        if (model == null) {
            return List.of();
        }
        return model.allElements().stream().filter(IconModel_V001.class::isInstance).map(IconModel_V001.class::cast).toList();
    }

    private static String describe(IconModel_V001 icon) {
        return "icon at (" + icon.x + ", " + icon.y + ")";
    }
}

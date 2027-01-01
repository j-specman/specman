package classman.diagram.sketchdiagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.DiagramSettingsModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Model of a sketch diagram as written in a sketchdiagram source. The order of the elements is the order in which they
 * are drawn, the last one on top. */
public class SketchDiagramModel_V001 {
    /** The word which starts the source of a sketch diagram. */
    public static final String KEYWORD = "sketchdiagram";

    /** Null for a diagram without a name. */
    public String name;
    /** Null if no change set changed the name. */
    public TextChangeModel_V001 nameChange;
    /** 8 hex characters without parentheses, null for a diagram without an ID. */
    public String id;
    /** What the editor remembers about the diagram, never null; the diagram has no settings if it is empty. */
    public DiagramSettingsModel_V001 settings = new DiagramSettingsModel_V001();
    /** The top level of the source in its order. A group holds its members itself; {@link #allElements} walks
     * through them. */
    public final List<AbstractElementModel_V001> elements = new ArrayList<>();

    public SketchDiagramModel_V001(String name) {
        this.name = name;
    }

    /** Every element depth first: a group is followed by its members. */
    public List<AbstractElementModel_V001> allElements() {
        List<AbstractElementModel_V001> result = new ArrayList<>();
        collect(elements, result);
        return result;
    }

    /** The links to other places, in the order of the source, those in groups too. */
    public List<LinkModel_V001> links() {
        return allElements().stream().filter(LinkModel_V001.class::isInstance).map(LinkModel_V001.class::cast).toList();
    }

    private void collect(List<AbstractElementModel_V001> level, List<AbstractElementModel_V001> result) {
        for (AbstractElementModel_V001 element : level) {
            result.add(element);
            if (element instanceof GroupModel_V001 group) {
                collect(group.members, result);
            }
        }
    }
}

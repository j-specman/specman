package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.model.v001.change.AbstractElementDeleter_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deletes an element of a sketch diagram, see {@link AbstractElementDeleter_V001}. With change tracking, a group is not
 * marked itself: its members are, each as if it were not grouped, and the group goes when nothing is left in it. The
 * lines glued to what goes are marked with it.
 */
public class SketchElementDeleter_V001 extends AbstractElementDeleter_V001<SketchDiagramModel_V001, AbstractElementModel_V001> {
    private final SketchChangeResolver_V001 resolver = new SketchChangeResolver_V001();

    @Override
    protected void accept(SketchDiagramModel_V001 model, String changeSet) {
        resolver.acceptKeepingGroups(model, changeSet);
    }

    @Override
    protected List<? extends AbstractElementModel_V001> goingWith(SketchDiagramModel_V001 model,
                                                                  AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> going = new ArrayList<>();
        addWithoutGroups(element, going);
        boolean grew = true;
        while (grew) {
            grew = addLinesGluedTo(model, going);
        }
        return going;
    }

    private void addWithoutGroups(AbstractElementModel_V001 element, List<AbstractElementModel_V001> going) {
        if (element instanceof GroupModel_V001 group) {
            group.members.forEach(member -> addWithoutGroups(member, going));
        }
        else {
            going.add(element);
        }
    }

    /** @return true if a line was added, which may be a closed line that others are glued to */
    private boolean addLinesGluedTo(SketchDiagramModel_V001 model, List<AbstractElementModel_V001> going) {
        Set<String> goingIds = new HashSet<>();
        for (AbstractElementModel_V001 element : going) {
            goingIds.add(element.id);
        }
        boolean added = false;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (element instanceof LineModel_V001 line && !going.contains(line) && isGluedToOneOf(line, goingIds)) {
                going.add(line);
                added = true;
            }
        }
        return added;
    }

    private boolean isGluedToOneOf(LineModel_V001 line, Set<String> ids) {
        return line.start.isGlued() && ids.contains(line.start.shapeId)
            || line.end.isGlued() && ids.contains(line.end.shapeId);
    }
}

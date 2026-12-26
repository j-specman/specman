package classman.diagram.sketchdiagram.model.v001.change;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.common.model.v001.change.TextSlotResolver_V001;
import classman.diagram.sketchdiagram.model.v001.GroupModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;

import java.util.List;
import java.util.Set;

/**
 * Accepts or rejects the change marks of one change set in a whole sketch diagram, see change(...) and was(...) in the
 * grammar. The model is changed in place. Marks of other change sets stay as they are.
 * <p>
 * A group which goes takes its members along, and a group which has no member left goes too. A group which has lost
 * members and has a single one left is dissolved: the member takes the place of the group. A line goes along with
 * a shape or closed line which it is glued to, because its end can't stay without it.
 */
public class SketchChangeResolver_V001 {

    /** Added things stay, removed things go, changed texts keep their new text. */
    public void accept(SketchDiagramModel_V001 model, String changeSet) {
        resolve(model, changeSet, ChangeResolution_V001.ACCEPT, true);
    }

    /** Added things go, removed things stay, changed texts get their backup back. */
    public void reject(SketchDiagramModel_V001 model, String changeSet) {
        resolve(model, changeSet, ChangeResolution_V001.REJECT, true);
    }

    /** Like {@link #accept}, but a group which is left with a single member stays a group: for what an editor deletes. */
    void acceptKeepingGroups(SketchDiagramModel_V001 model, String changeSet) {
        resolve(model, changeSet, ChangeResolution_V001.ACCEPT, false);
    }

    private void resolve(SketchDiagramModel_V001 model, String changeSet, ChangeResolution_V001 resolution,
                         boolean dissolvesLoneMembers) {
        Set<AbstractElementModel_V001> vanishing = new SketchVanishingElements_V001(changeSet, resolution).in(model);
        removeFrom(model.elements, vanishing, dissolvesLoneMembers);
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (isMine(element.change, changeSet)) {
                element.change = null;
            }
        }
        new TextSlotResolver_V001(changeSet, resolution).resolve(SketchTextSlots_V001.of(model));
    }

    private void removeFrom(List<AbstractElementModel_V001> level, Set<AbstractElementModel_V001> vanishing,
                            boolean dissolvesLoneMembers) {
        level.removeIf(vanishing::contains);
        for (int index = 0; index < level.size(); index++) {
            if (level.get(index) instanceof GroupModel_V001 group) {
                int membersBefore = group.members.size();
                removeFrom(group.members, vanishing, dissolvesLoneMembers);
                if (dissolvesLoneMembers && membersBefore > 1 && group.members.size() == 1) {
                    level.set(index, group.members.get(0));
                }
            }
        }
    }

    private boolean isMine(ChangeModel_V001 change, String changeSet) {
        return change != null && change.changeSet.equals(changeSet);
    }
}

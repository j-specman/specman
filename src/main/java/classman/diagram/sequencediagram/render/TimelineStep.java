package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

/** One point of the time line of a diagram, in the order the layout walks it: the events depth first, and where a
 * fragment and each of its operands open and close. */
final class TimelineStep {
    final TimelineStepKind kind;
    /** The message or destroy of an EVENT step, else null. */
    final EventModel_V001 event;
    /** The fragment of a step which opens or closes a fragment or an operand, else null. */
    final FragmentModel_V001 fragment;
    /** The operand of a step which opens or closes one, else null. */
    final OperandModel_V001 operand;

    private TimelineStep(TimelineStepKind kind, EventModel_V001 event, FragmentModel_V001 fragment,
                         OperandModel_V001 operand) {
        this.kind = kind;
        this.event = event;
        this.fragment = fragment;
        this.operand = operand;
    }

    /** @return the steps of the diagram: its messages and destroys in the order of the time, with the fragments around
     * the ones which stand inside of them */
    static List<TimelineStep> of(SequenceDiagramModel_V001 model) {
        List<TimelineStep> steps = new ArrayList<>();
        addSteps(model.elements, steps);
        return steps;
    }

    private static void addSteps(List<? extends AbstractElementModel_V001> level, List<TimelineStep> steps) {
        for (AbstractElementModel_V001 element : level) {
            if (element instanceof FragmentModel_V001 fragment) {
                steps.add(new TimelineStep(TimelineStepKind.FRAGMENT_OPEN, null, fragment, null));
                for (OperandModel_V001 operand : fragment.operands) {
                    steps.add(new TimelineStep(TimelineStepKind.OPERAND_OPEN, null, fragment, operand));
                    addSteps(operand.events, steps);
                    steps.add(new TimelineStep(TimelineStepKind.OPERAND_CLOSE, null, fragment, operand));
                }
                steps.add(new TimelineStep(TimelineStepKind.FRAGMENT_CLOSE, null, fragment, null));
            } else if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
                steps.add(new TimelineStep(TimelineStepKind.EVENT, (EventModel_V001) element, null, null));
            }
        }
    }
}

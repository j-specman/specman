package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Model of one operand of a fragment: the events of the case it covers, with a guard which names the case. */
public class OperandModel_V001 extends AbstractElementModel_V001 {
    /** The height of the operand box in pixels, null if the events inside decide. */
    public Integer height;
    /** The text in the square brackets, without them. Null if the operand has no guard. A removed guard is the empty
     * string with the mark. */
    public String guard;
    /** Null if no change set changed the guard. */
    public TextChangeModel_V001 guardChange;
    /** Where the user has put the guard in the operand box, null if it stands in the top left corner. */
    public GuardPlaceModel_V001 guardPlace;
    /** The events of the operand in the order of the source, which is the time: messages, destroys, fragments. */
    public final List<EventModel_V001> events = new ArrayList<>();

    /** @return the events of the operand, each followed by what stands inside of it if it is a fragment, depth first */
    public List<AbstractElementModel_V001> contents() {
        List<AbstractElementModel_V001> contents = new ArrayList<>();
        for (EventModel_V001 event : events) {
            contents.add(event);
            if (event instanceof FragmentModel_V001 inner) {
                contents.addAll(inner.contents());
            }
        }
        return contents;
    }
}

package classman.sequencediagram.model.v001.change;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.common.model.v001.change.AbstractElementDeleter_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Deletes a lifeline, a message or a note from a sequence diagram, together with what hangs on it: the messages which start or
 * end at a lifeline. See {@link AbstractElementDeleter_V001} for the rules with and without change tracking.
 */
public class SequenceElementDeleter_V001
    extends AbstractElementDeleter_V001<SequenceDiagramModel_V001, AbstractElementModel_V001> {
    private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();

    @Override
    protected void accept(SequenceDiagramModel_V001 model, String changeSet) {
        resolver.accept(model, changeSet);
    }

    /** The element and, for a lifeline, the messages which start or end at it. */
    @Override
    protected List<AbstractElementModel_V001> goingWith(SequenceDiagramModel_V001 model,
                                                        AbstractElementModel_V001 element) {
        List<AbstractElementModel_V001> going = new ArrayList<>();
        going.add(element);
        if (element instanceof LifelineModel_V001 lifeline && lifeline.id != null) {
            for (MessageModel_V001 message : model.messages()) {
                if (message.endsAt(lifeline.id)) {
                    going.add(message);
                }
            }
        }
        return going;
    }
}

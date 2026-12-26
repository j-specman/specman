package classman.diagram.sequencediagram.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;

/** An element which takes a row of the time: a message or a destroy. The order of the events in the source is the time. */
public abstract class EventModel_V001 extends AbstractElementModel_V001 {
    /** The y of the arrow (of a destroy: of the middle of its X) in the pixels of the diagram, null if the layout puts the
     * event directly below the one before. A y which would put the event above the one before is raised: a message stands
     * as close below the one before as its text stays clear of the arrow, a destroy and a create keep the usual distance,
     * because the time doesn't change by itself. */
    public Integer y;
}

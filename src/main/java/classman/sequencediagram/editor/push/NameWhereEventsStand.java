package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** The last rule: an event which the push has pinned at its old place, and which the layout has moved lower since,
 * gets the y of the place where it stands, so that the y which is written is not one the layout overrules. */
final class NameWhereEventsStand implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (EventModel_V001 event : run.model.timeline()) {
      if (run.isPinnedAbove(event, places)) {
        run.place(event, places.of(event));
        written = true;
      }
    }
    return written;
  }
}

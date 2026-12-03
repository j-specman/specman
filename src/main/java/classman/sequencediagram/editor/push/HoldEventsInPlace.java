package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** Puts back an event which the layout has moved up, because the event before it moved away: the order of the events
 * is the time, so what isn't pushed down stays where it was, and it takes a y to say so. */
final class HoldEventsInPlace implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (EventModel_V001 event : run.model.timeline()) {
      double before = run.baseline.of(event);
      if (places.of(event) < before - PushRun.ROUNDING) {
        written |= run.raise(event, before, places);
      }
    }
    return written;
  }
}

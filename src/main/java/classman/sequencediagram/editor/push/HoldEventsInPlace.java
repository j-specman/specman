package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** Puts back an event which the layout has moved up, because the event before it moved away upwards: the order of the
 * events is the time, and what a push up doesn't move stays where it was, which takes a y to say. */
final class HoldEventsInPlace implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (EventModel_V001 event : run.model.timeline()) {
      double before = run.baseline.of(event);
      if (!run.isWanted(event) && places.of(event) < before - PushRun.ROUNDING) {
        written |= run.raise(event, before, places);
      }
    }
    return written;
  }
}

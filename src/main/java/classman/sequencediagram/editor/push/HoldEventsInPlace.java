package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** Keeps what the push doesn't move where it was: an event which the layout has moved up, because the event before it
 * moved away, gets its old y; an event which has no y and has been moved down only because it flows after one which
 * moved gets its old y too, so it moves only as far as it has to, to keep clear of what is above it. The order of the
 * events is the time, and a push makes room where it is needed, not everywhere behind it. */
final class HoldEventsInPlace implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (EventModel_V001 event : run.model.timeline()) {
      double before = run.baseline.of(event);
      double now = places.of(event);
      if (run.isWanted(event)) {
        continue;
      }
      if (now < before - PushRun.ROUNDING) {
        written |= run.raise(event, before, places);
      }
      else if (now > before + PushRun.ROUNDING && event.y == null) {
        run.pin(event, before);
        written = true;
      }
    }
    return written;
  }
}

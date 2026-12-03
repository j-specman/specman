package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;

/** Puts an event which the layout pushed down behind the events which it has nothing to do with, in front of the ones
 * which moved past its old place (decision 1 of B2). An event which one with a lifeline in common pushed is not moved. */
final class ReorderUnrelatedEvents extends EventReordering implements PushRule {
  private static final double SAME_Y = 0.01;

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    return reorder(run, places);
  }

  /** The event belongs as far forward as it is above where the events before it are now, but not at all if one of them
   * has a lifeline in common with it. */
  @Override
  int targetSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level, List<Integer> slots,
                 int k) {
    EventModel_V001 event = (EventModel_V001) level.get(slots.get(k));
    int target = k;
    while (target > 0) {
      EventModel_V001 before = (EventModel_V001) level.get(slots.get(target - 1));
      if (EventLifelines.share(before, event)) {
        return k;
      }
      if (run.desiredY(event) >= places.of(before) - SAME_Y) {
        break;
      }
      target--;
    }
    return target;
  }
}

package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;

import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Puts the messages which move down behind the events which they pass and have nothing to do with: those stay where they
 * are, so the push doesn't move more than it has to, and the order on a lifeline is kept, except for the events which the
 * group has torn through: it goes behind them as well. A passed event which has no y
 * would flow along with the row which it follows now, so it gets its old y. The moved messages keep their order among
 * each other. */
final class ReorderMovedDown extends EventReordering {
  private final Set<? extends EventModel_V001> group;
  private final ToDoubleFunction<EventModel_V001> desiredY;
  private final Set<EventModel_V001> tornThrough;

  /** @param group the events which move
   * @param desiredY where an event of the group is to stand
   * @param tornThrough the events with a lifeline in common with the group which it may go behind */
  ReorderMovedDown(Set<? extends EventModel_V001> group, ToDoubleFunction<EventModel_V001> desiredY,
                   Set<EventModel_V001> tornThrough) {
    this.group = group;
    this.desiredY = desiredY;
    this.tornThrough = tornThrough;
  }

  /** The event belongs behind each event after it which is above where it is to stand, but not behind one with a lifeline
   * in common with it, unless it was torn through, nor behind another one which moves. */
  @Override
  int laterSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level, List<Integer> slots,
                int k) {
    EventModel_V001 event = (EventModel_V001) level.get(slots.get(k));
    int target = k;
    while (group.contains(event) && target < slots.size() - 1) {
      EventModel_V001 after = (EventModel_V001) level.get(slots.get(target + 1));
      boolean isBlocking = EventLifelines.share(after, event) && !tornThrough.contains(after);
      if (group.contains(after) || isBlocking
          || !tornThrough.contains(after) && run.baseline.of(after) >= desiredY.applyAsDouble(event) - PushRun.SAME_Y) {
        break;
      }
      holdPassed(run, after);
      target++;
    }
    return target;
  }

  private void holdPassed(PushRun run, EventModel_V001 passed) {
    run.markPassed(passed);
    if (passed.y == null) {
      run.place(passed, run.baseline.of(passed));
    }
  }
}

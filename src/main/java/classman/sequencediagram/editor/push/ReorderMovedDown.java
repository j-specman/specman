package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;

import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Puts the messages which move down behind the events which they pass and have nothing to do with: those stay where they
 * are, so the push doesn't move more than it has to, and the order on a lifeline is kept. A passed event which has no y
 * would flow along with the row which it follows now, so it gets its old y. The moved messages keep their order among
 * each other. */
final class ReorderMovedDown extends EventReordering {
  private final Set<? extends EventModel_V001> group;
  private final ToDoubleFunction<EventModel_V001> desiredY;

  /** @param group the events which move
   * @param desiredY where an event of the group is to stand */
  ReorderMovedDown(Set<? extends EventModel_V001> group, ToDoubleFunction<EventModel_V001> desiredY) {
    this.group = group;
    this.desiredY = desiredY;
  }

  /** The event belongs behind each event after it which is above where it is to stand, but not behind one with a lifeline
   * in common with it, nor behind another one which moves. */
  @Override
  int laterSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level, List<Integer> slots,
                int k) {
    EventModel_V001 event = (EventModel_V001) level.get(slots.get(k));
    int target = k;
    while (group.contains(event) && target < slots.size() - 1) {
      EventModel_V001 after = (EventModel_V001) level.get(slots.get(target + 1));
      if (group.contains(after) || EventLifelines.share(after, event)
          || run.baseline.of(after) >= desiredY.applyAsDouble(event) - PushRun.SAME_Y) {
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

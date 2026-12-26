package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;

import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Puts the messages which move up in front of the events which they pass and have nothing to do with: those stay where
 * they are, and the order on a lifeline is kept, except for the events which the group has torn through. The moved messages keep their order among each other. */
final class ReorderMovedUp extends EventReordering {
  private final Set<? extends EventModel_V001> group;
  private final ToDoubleFunction<EventModel_V001> desiredY;
  private final Set<EventModel_V001> tornThrough;

  /** @param group the events which move
   * @param desiredY where an event of the group is to stand
   * @param tornThrough the events with a lifeline in common with the group which it may go before */
  ReorderMovedUp(Set<? extends EventModel_V001> group, ToDoubleFunction<EventModel_V001> desiredY,
                 Set<EventModel_V001> tornThrough) {
    this.group = group;
    this.desiredY = desiredY;
    this.tornThrough = tornThrough;
  }

  /** The event belongs as far forward as it is above where the events before it were, but not before one with a lifeline
   * in common with it, nor before another one which moves. */
  @Override
  int earlierSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level, List<Integer> slots,
                 int k) {
    EventModel_V001 event = (EventModel_V001) level.get(slots.get(k));
    int target = k;
    while (group.contains(event) && target > 0) {
      EventModel_V001 before = (EventModel_V001) level.get(slots.get(target - 1));
      boolean isBlocking = EventLifelines.share(before, event) && !tornThrough.contains(before);
      if (group.contains(before) || isBlocking
          || !tornThrough.contains(before) && desiredY.applyAsDouble(event) >= run.baseline.of(before) - PushRun.SAME_Y) {
        break;
      }
      target--;
    }
    return target;
  }
}

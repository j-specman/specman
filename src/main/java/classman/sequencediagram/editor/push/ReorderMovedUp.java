package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;

import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Puts the messages which move up in front of the events which they pass and have nothing to do with: those stay where
 * they are, and the order on a lifeline is kept. The moved messages keep their order among each other. */
final class ReorderMovedUp extends EventReordering {
  private static final double SAME_Y = 0.01;
  private final Set<? extends EventModel_V001> group;
  private final ToDoubleFunction<EventModel_V001> desiredY;

  /** @param group the events which move
   * @param desiredY where an event of the group is to stand */
  ReorderMovedUp(Set<? extends EventModel_V001> group, ToDoubleFunction<EventModel_V001> desiredY) {
    this.group = group;
    this.desiredY = desiredY;
  }

  /** The event belongs as far forward as it is above where the events before it were, but not before one with a lifeline
   * in common with it, nor before another one which moves. */
  @Override
  int targetSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level, List<Integer> slots,
                 int k) {
    EventModel_V001 event = (EventModel_V001) level.get(slots.get(k));
    int target = k;
    while (group.contains(event) && target > 0) {
      EventModel_V001 before = (EventModel_V001) level.get(slots.get(target - 1));
      if (group.contains(before) || EventLifelines.share(before, event)
          || desiredY.applyAsDouble(event) >= run.baseline.of(before) - SAME_Y) {
        break;
      }
      target--;
    }
    return target;
  }
}

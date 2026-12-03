package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;

/** Puts an event which the layout pushed down behind the events which it has nothing to do with, in front of the ones
 * which moved past its old place: only the order on a lifeline is content, so what no push touches stays where it
 * was, and what has moved comes after it in the source (decision 1 of B2). An event which one with a lifeline in common
 * pushed is not moved, and no event moves into or out of a fragment. */
final class ReorderUnrelatedEvents implements PushRule {
  private static final double SAME_Y = 0.01;

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = reorder(run, places, run.model.elements);
    for (FragmentModel_V001 fragment : run.model.fragments()) {
      for (OperandModel_V001 operand : fragment.operands) {
        written |= reorder(run, places, operand.events);
      }
    }
    return written;
  }

  private <T extends AbstractElementModel_V001> boolean reorder(PushRun run, EventPlaces places, List<T> level) {
    boolean written = false;
    for (List<Integer> slots : slotsOf(level)) {
      for (int k = 1; k < slots.size(); k++) {
        int target = targetSlot(run, places, level, slots, k);
        for (int slot = k; slot > target; slot--) {
          run.edits.swap(level, slots.get(slot - 1), slots.get(slot));
          written = true;
        }
      }
    }
    return written;
  }

  /** @return the positions of the messages and destroys in the list, one list of positions for each stretch between
   * two fragments */
  private List<List<Integer>> slotsOf(List<? extends AbstractElementModel_V001> level) {
    List<List<Integer>> stretches = new ArrayList<>();
    List<Integer> stretch = new ArrayList<>();
    for (int i = 0; i < level.size(); i++) {
      AbstractElementModel_V001 element = level.get(i);
      if (element instanceof FragmentModel_V001) {
        stretches.add(stretch);
        stretch = new ArrayList<>();
      }
      else if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001) {
        stretch.add(i);
      }
    }
    stretches.add(stretch);
    return stretches;
  }

  /** @return the slot where the event at slot k belongs: as far forward as it is above where the events before it are
   * now, but not at all if one of them has a lifeline in common with it */
  private int targetSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level,
                         List<Integer> slots, int k) {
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

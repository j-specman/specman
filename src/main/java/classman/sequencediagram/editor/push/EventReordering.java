package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Puts events in front of others in the source, where the time of the diagram allows it: only the order on a lifeline is
 * content, so two events with no lifeline in common may change places. No event moves into or out of a fragment, and
 * none passes one. What decides where an event belongs is up to the subclass. */
abstract class EventReordering {
  /** @param places where the events are in the layout which the push has to improve
   * @return true if an event has been moved */
  final boolean reorder(PushRun run, EventPlaces places) {
    boolean written = reorder(run, places, run.model.elements);
    for (FragmentModel_V001 fragment : run.model.fragments()) {
      for (OperandModel_V001 operand : fragment.operands) {
        written |= reorder(run, places, operand.events);
      }
    }
    return written;
  }

  /** @return the slot where the event at slot k of the stretch belongs, k if it stays; the slots are the positions in
   * the list of the messages and destroys between two fragments */
  abstract int targetSlot(PushRun run, EventPlaces places, List<? extends AbstractElementModel_V001> level,
                          List<Integer> slots, int k);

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
}

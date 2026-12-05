package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.OperandModel_V001;
import classman.sequencediagram.model.v001.rules.FragmentCoverage_V001;
import classman.sequencediagram.render.FragmentArea;
import classman.sequencediagram.render.OperandArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Moves the messages which are pulled up or down into the operand, or out to the top level, which the y of each of them
 * says (rule 19 of the editor specification): the border of a fragment, or the line between two operands, is no barrier.
 * A message stays in its list if the y is still in it. An operand which loses a message keeps its height, as a least height,
 * so that the gesture changes nothing else. A y in the header row of an operand takes no message, nor does a fragment
 * which covers no lifeline of it (its box would have to grow to that lifeline): nothing moves then, and the push is marked
 * as forbidden by the caller; the group stays in its lists and goes where the layout lets it. A fragment which holds nothing but messages of the group moves along with it ({@link
 * CarriedFragments}), so its messages stay in it wherever the y goes, and no other message goes into it.
 */
final class Rehoming {
  private final PushRun run;
  private final SequenceDiagramLayout baseline;
  private final Set<MessageModel_V001> group;
  private final ToDoubleFunction<EventModel_V001> desiredY;
  private final SourceNesting nesting;
  private final CarriedFragments carried;
  private final EventPlaces wanted;

  /** @param baseline the layout of the model before the push, which tells where the fragments and operands are
   * @param group the messages which move
   * @param desiredY where each of them is to stand
   * @param carriesFragments false for a single message which is pulled by itself: it can leave a fragment even if it is
   * all that the fragment holds, which then stays behind */
  Rehoming(PushRun run, SequenceDiagramLayout baseline, Set<MessageModel_V001> group,
           ToDoubleFunction<EventModel_V001> desiredY, boolean carriesFragments) {
    this.run = run;
    this.baseline = baseline;
    this.group = group;
    this.desiredY = desiredY;
    this.nesting = new SourceNesting(run.model);
    this.carried = new CarriedFragments(run.model, nesting, carriesFragments ? group : Set.of());
    this.wanted = run.baseline.with(group, desiredY);
  }

  /** @return true if a message would have to stand where none can: nothing is moved then */
  boolean apply() {
    List<MessageModel_V001> moving = new ArrayList<>();
    for (EventModel_V001 event : run.model.timeline()) {
      if (!isFree(event)) {
        continue;
      }
      MessageModel_V001 message = (MessageModel_V001) event;
      InsertionPlace place = placeOf(message);
      if (place == null) {
        return true;
      }
      if (isElsewhere(place, message)) {
        moving.add(message);
      }
    }
    for (MessageModel_V001 message : moving) {
      moveTo(message, placeOf(message));
    }
    return false;
  }

  /** @return true for a message of the group which is not in a fragment that moves along with the group */
  private boolean isFree(EventModel_V001 event) {
    return event instanceof MessageModel_V001 message && group.contains(message)
      && !carried.containList(nesting.listOf(message));
  }

  /** @return where the message belongs by its wanted y, null if there is no such place for it: the y is in the header row of
   * an operand, or the fragment there covers no lifeline of the message */
  private InsertionPlace placeOf(MessageModel_V001 message) {
    InsertionPlace place;
    try {
      place = InsertionSlot.of(run.model, baseline, wanted, desiredY.applyAsDouble(message), carried.fragments(),
        baseline.areaOf(message).frame());
    }
    catch (IllegalArgumentException headerRow) {
      return null;
    }
    boolean isOtherList = place.list != nesting.listOf(message);
    return isOtherList && !isCoveredBy(nesting.fragmentsAround(place.list), message) ? null : place;
  }

  /** @return false if one of the fragments covers no lifeline of the message: the box would have to grow to the lifeline,
   * which the user doesn't want, so the message is not taken in */
  private boolean isCoveredBy(List<FragmentModel_V001> fragments, MessageModel_V001 message) {
    for (FragmentModel_V001 fragment : fragments) {
      Set<String> covered = FragmentCoverage_V001.of(run.model, fragment);
      boolean isOutside = (message.fromId != null && !covered.contains(message.fromId))
        || (message.toId != null && !covered.contains(message.toId));
      if (!covered.isEmpty() && isOutside) {
        return false;
      }
    }
    return true;
  }

  /** @return true if the place is in another list than the message, or on the other side of a fragment in its own list,
   * which no reordering of events can pass: the message has to be taken out and put in again */
  private boolean isElsewhere(InsertionPlace place, MessageModel_V001 message) {
    List<?> list = nesting.listOf(message);
    if (place.list != list) {
      return true;
    }
    int current = SourceNesting.indexIn(list, message);
    for (int i = Math.min(current + 1, place.index); i < Math.max(current, place.index); i++) {
      if (list.get(i) instanceof FragmentModel_V001 fragment && !carried.contain(fragment)) {
        return true;
      }
    }
    return false;
  }

  /** Puts the message into the place, and lets the operands which lost it keep their height. */
  private void moveTo(MessageModel_V001 message, InsertionPlace place) {
    List<OperandModel_V001> before = nesting.operandsOf(message);
    List<?> from = nesting.listOf(message);
    int removedAt = SourceNesting.indexIn(from, message);
    if (from == place.list) {
      pinFragmentsBesideWhichItPasses(message, from, removedAt, place.index);
    }
    run.edits.remove(writable(from), message);
    run.edits.add(writable(place.list), from == place.list && removedAt < place.index ? place.index - 1 : place.index,
      message);
    List<OperandModel_V001> after = nesting.operandsOf(message);
    before.stream().filter(operand -> after.stream().noneMatch(kept -> kept == operand)).forEach(this::keepHeight);
  }

  /** A fragment which has no y of its own and which the message goes past while it stands beside the box would flow up into
   * the row which the message leaves: it gets the y of its top, so that it stays where it is. */
  private void pinFragmentsBesideWhichItPasses(MessageModel_V001 message, List<?> list, int from, int to) {
    for (int i = Math.min(from + 1, to); i < Math.max(from, to); i++) {
      if (list.get(i) instanceof FragmentModel_V001 fragment && fragment.y == null
          && baseline.areaOf(fragment).isBeside(baseline.areaOf(message).frame())) {
        run.place(fragment, baseline.areaOf(fragment).box.y);
      }
    }
  }

  /** The operand which lost a message stays as high as it was. */
  private void keepHeight(OperandModel_V001 operand) {
    for (FragmentArea fragment : baseline.fragmentAreas) {
      for (OperandArea area : fragment.operands) {
        int height = (int) Math.ceil(area.box.height);
        if (area.operand == operand && (operand.height == null || operand.height < height)) {
          run.edits.setOperandHeight(operand, height);
        }
      }
    }
  }

  @SuppressWarnings("unchecked")
  private static List<Object> writable(List<?> list) {
    return (List<Object>) list;
  }
}

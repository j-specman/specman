package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The events which come after something which has been put into the diagram or moved down, in the order of the time: the
 * ones which have to make room for it, all together. */
final class FollowerEvents {
  private FollowerEvents() {
  }

  /** @return the messages, destroys and fragments after the message */
  static List<EventModel_V001> afterMessage(SequenceDiagramModel_V001 model, MessageModel_V001 message) {
    List<EventModel_V001> followers = new ArrayList<>();
    boolean isAfter = false;
    for (AbstractElementModel_V001 element : model.allElements()) {
      if (element == message) {
        isAfter = true;
      }
      else if (isAfter && isEvent(element)) {
        followers.add((EventModel_V001) element);
      }
    }
    return followers;
  }

  /** @return the messages, destroys and fragments after the first message of the group, but the group itself, the events
   * which the group has passed and stay where they are, and the fragments which hold messages of the group */
  static List<EventModel_V001> afterGroup(PushRun run, Set<MessageModel_V001> group) {
    List<EventModel_V001> followers = new ArrayList<>();
    boolean isAfter = false;
    for (AbstractElementModel_V001 element : run.model.allElements()) {
      if (element instanceof MessageModel_V001 message && group.contains(message)) {
        isAfter = true;
      }
      else if (isAfter && isEvent(element) && !run.isPassed((EventModel_V001) element)
          && !holdsOneOf(element, group)) {
        followers.add((EventModel_V001) element);
      }
    }
    return followers;
  }

  /** @param moves true for the events which are not followers, because they move with the fragment or are inside of it
   * @return the messages, destroys and fragments after the fragment, but those */
  static List<EventModel_V001> afterFragment(SequenceDiagramModel_V001 model, FragmentModel_V001 fragment,
                                             Predicate<EventModel_V001> moves) {
    List<EventModel_V001> followers = new ArrayList<>();
    boolean isAfter = false;
    for (AbstractElementModel_V001 element : model.allElements()) {
      if (element == fragment) {
        isAfter = true;
      }
      else if (isAfter && isEvent(element) && !moves.test((EventModel_V001) element)) {
        followers.add((EventModel_V001) element);
      }
    }
    return followers;
  }

  /** @return true for the elements which take a place in the time: messages, destroys and fragments */
  static boolean isEvent(AbstractElementModel_V001 element) {
    return element instanceof MessageModel_V001 || element instanceof DestroyModel_V001
      || element instanceof FragmentModel_V001;
  }

  private static boolean holdsOneOf(AbstractElementModel_V001 element, Set<MessageModel_V001> group) {
    return element instanceof FragmentModel_V001 fragment && fragment.contents().stream().anyMatch(group::contains);
  }
}

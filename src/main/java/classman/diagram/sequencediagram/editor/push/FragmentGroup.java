package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** What moves when a fragment is moved up or down (rule 21 of the editor specification): the fragment with everything
 * inside of it, and, as with every message which moves, the messages at the bars which the messages inside start (rule 10:
 * the bars which reach out of the fragment below stay as long). Everything inside keeps its distance to the box, so only
 * the events which have a y of their own get a new one; the rest flows along with the box. */
final class FragmentGroup {
  private final FragmentModel_V001 fragment;
  private final Set<EventModel_V001> inside = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Set<MessageModel_V001> messages;

  private FragmentGroup(FragmentModel_V001 fragment, Set<EventModel_V001> inside, Set<MessageModel_V001> messages) {
    this.fragment = fragment;
    this.inside.addAll(inside);
    this.messages = messages;
  }

  static FragmentGroup of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline, FragmentModel_V001 fragment) {
    Set<EventModel_V001> inside = Collections.newSetFromMap(new IdentityHashMap<>());
    List<MessageModel_V001> seeds = new ArrayList<>();
    inside.add(fragment);
    for (Object element : fragment.contents()) {
      if (element instanceof MessageModel_V001 message) {
        seeds.add(message);
      }
      if (element instanceof MessageModel_V001 || element instanceof DestroyModel_V001
          || element instanceof FragmentModel_V001) {
        inside.add((EventModel_V001) element);
      }
    }
    return new FragmentGroup(fragment, inside, MovingGroup.of(model, baseline, seeds));
  }

  /** @return true if the event moves: it is inside of the fragment or is carried along */
  boolean moves(EventModel_V001 event) {
    return inside.contains(event) || event instanceof MessageModel_V001 message && messages.contains(message);
  }

  /** @return the events which get a y of their own: the fragment, what is inside of it and has a y, and the carried
   * messages which are not inside, which would stay where their row is otherwise */
  List<EventModel_V001> placed() {
    List<EventModel_V001> placed = new ArrayList<>();
    placed.add(fragment);
    for (EventModel_V001 event : inside) {
      if (event != fragment && event.y != null) {
        placed.add(event);
      }
    }
    for (MessageModel_V001 message : messages) {
      if (!inside.contains(message)) {
        placed.add(message);
      }
    }
    return placed;
  }

  /** @return the messages, destroys and fragments inside of the fragment which have no y: they move with the box
   * without a y */
  List<EventModel_V001> flowing() {
    List<EventModel_V001> flowing = new ArrayList<>();
    for (EventModel_V001 event : inside) {
      if (event.y == null && event != fragment) {
        flowing.add(event);
      }
    }
    return flowing;
  }

  /** @return the events whose room above is measured when the fragment moves up: the fragment, and the carried messages
   * which are not inside, which stand in rows of their own */
  Set<EventModel_V001> measured() {
    Set<EventModel_V001> measured = Collections.newSetFromMap(new IdentityHashMap<>());
    measured.add(fragment);
    for (MessageModel_V001 message : messages) {
      if (!inside.contains(message)) {
        measured.add(message);
      }
    }
    return measured;
  }

  /** @return where the event is in the layout */
  static double placeOf(EventModel_V001 event, SequenceDiagramLayout layout, EventPlaces places) {
    return event instanceof FragmentModel_V001 fragment ? layout.areaOf(fragment).box.y : places.of(event);
  }
}

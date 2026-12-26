package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** What a drag moves up or down: a message with everything which goes with it, a bar with all the messages at it, or a
 * fragment with everything inside of it. A group of messages carries the fragments with it whose whole content belongs to
 * the group: they move as a whole, the top with the content; a fragment which holds something that stays keeps its top
 * and its box grows or shrinks. */
final class Movement {
  private final MessageModel_V001 message;
  private final ActivationModel_V001 bar;
  private final FragmentModel_V001 fragment;
  private final Set<FragmentModel_V001> fragments;

  private Movement(MessageModel_V001 message, ActivationModel_V001 bar, FragmentModel_V001 fragment,
                   Set<FragmentModel_V001> fragments) {
    this.message = message;
    this.bar = bar;
    this.fragment = fragment;
    this.fragments = fragments;
  }

  static Movement ofMessage(MessageModel_V001 message) {
    return new Movement(message, null, null, Set.of());
  }

  static Movement ofBar(ActivationModel_V001 bar) {
    return new Movement(null, bar, null, Set.of());
  }

  static Movement ofFragment(FragmentModel_V001 fragment) {
    return new Movement(null, null, fragment, Set.of(fragment));
  }

  /** @return the same movement which carries the outermost fragments whose whole content is in the group, none for a
   * message which is moved alone: it leaves its fragment */
  Movement carrying(SequenceDiagramModel_V001 model, Set<MessageModel_V001> group) {
    if (fragment != null || isLoneMessage(group)) {
      return this;
    }
    Set<FragmentModel_V001> carried = new CarriedFragments(model, new SourceNesting(model), group).fragments();
    Set<FragmentModel_V001> outermost = new LinkedHashSet<>();
    for (FragmentModel_V001 candidate : carried) {
      if (carried.stream().noneMatch(other -> other != candidate && other.contents().contains(candidate))) {
        outermost.add(candidate);
      }
    }
    return new Movement(message, bar, null, outermost);
  }

  /** @return true if fragments move as a whole with the movement */
  boolean hasFragments() {
    return !fragments.isEmpty();
  }

  /** @return true if a fragment is dragged by itself: it pushes what follows it, other fragments too, as a message does
   * not push a fragment but a fragment pushes everything */
  boolean isFragmentDrag() {
    return fragment != null;
  }

  /** @return the fragments which move as a whole */
  Set<FragmentModel_V001> fragments() {
    return fragments;
  }

  /** @return the messages which move together, see {@link MovingGroup}; for a fragment the ones inside of it and the
   * ones carried along with them
   * @throws IllegalArgumentException if the bar isn't one of the layout */
  Set<MessageModel_V001> group(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    return MovingGroup.of(model, layout, seeds(layout));
  }

  /** @return true if a message is dragged and nothing goes with it: it may tear through barriers and leave its bars */
  boolean isLoneMessage(Set<MessageModel_V001> group) {
    return message != null && group.size() == 1;
  }

  /** @return the messages of the group which are put at a place of their own: those outside of the fragments which move
   * as a whole, the ones inside ride along with the box */
  Set<MessageModel_V001> carried(Set<MessageModel_V001> group) {
    if (fragments.isEmpty()) {
      return group;
    }
    Set<MessageModel_V001> outside = Collections.newSetFromMap(new IdentityHashMap<>());
    for (MessageModel_V001 candidate : group) {
      if (!isInside(candidate)) {
        outside.add(candidate);
      }
    }
    return outside;
  }

  /** @return true if the event is a fragment which moves as a whole or inside of one */
  boolean isInside(EventModel_V001 event) {
    return fragments.stream().anyMatch(moved -> event == moved || moved.contents().contains(event));
  }

  /** @param shift how far down, negative for up
   * @return the events which are put at a place of their own: the messages of the group outside of the moving fragments,
   * and those fragments */
  Map<EventModel_V001, Double> shifted(SequenceDiagramLayout layout, Set<MessageModel_V001> group, double shift) {
    EventPlaces places = new EventPlaces(layout);
    Map<EventModel_V001, Double> wanted = new IdentityHashMap<>();
    carried(group).forEach(moved -> wanted.put(moved, places.of(moved) + shift));
    for (FragmentModel_V001 moving : fragments) {
      wanted.put(moving, layout.areaOf(moving).box.y + shift);
    }
    return wanted;
  }

  /** @param shift how far down, negative for up
   * @return the place of every message of the group, also of those inside of the moving fragments, and of the fragments */
  Map<EventModel_V001, Double> shiftedAll(SequenceDiagramLayout layout, Set<MessageModel_V001> group, double shift) {
    EventPlaces places = new EventPlaces(layout);
    Map<EventModel_V001, Double> wanted = new IdentityHashMap<>();
    group.forEach(moved -> wanted.put(moved, places.of(moved) + shift));
    for (FragmentModel_V001 moving : fragments) {
      wanted.put(moving, layout.areaOf(moving).box.y + shift);
    }
    return wanted;
  }

  /** @return how far the movement can go up because of what stops it above: the layout tells, with the movement let
   * loose; the bars next to the group count too, see {@link #upwardCap}, unless a fragment is dragged by itself */
  double upwardLimit(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                     Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter, Set<MessageModel_V001> group,
                     List<Barrier> tearable) {
    if (fragments.isEmpty()) {
      return Math.min(UpwardLimit.of(model, layout, layouter, group, tearable), upwardCap(model, layout, group));
    }
    Set<MessageModel_V001> carried = carried(group);
    Set<EventModel_V001> loosened = Collections.newSetFromMap(new IdentityHashMap<>());
    loosened.addAll(carried);
    loosened.addAll(fragments);
    double limit = UpwardLimit.of(model, layout, layouter, loosened, loosened, List.of(),
      scratch -> new ReorderMovedUp(loosened, event -> Double.NEGATIVE_INFINITY, Set.of())
        .reorder(scratch, scratch.baseline));
    return fragment != null ? limit : Math.min(limit, upwardCap(model, layout, group));
  }

  /** Notes in the run that the fragments which move as a whole, and the ones inside of them, have moved by the shift, so
   * that the room for what follows is not made for their growth. */
  void noteMoved(PushRun run, SequenceDiagramLayout baseline, double shift) {
    for (FragmentModel_V001 moving : fragments) {
      run.follow(moving, baseline.areaOf(moving).box.y + shift);
      for (Object element : moving.contents()) {
        if (element instanceof FragmentModel_V001 inner) {
          run.follow(inner, baseline.areaOf(inner).box.y + shift);
        }
      }
    }
  }

  /** @return the events which move down together to make room below the movement */
  List<EventModel_V001> followers(PushRun run, Set<MessageModel_V001> group) {
    if (fragment == null) {
      return FollowerEvents.afterGroup(run, group).stream().filter(event -> !isInside(event)).toList();
    }
    return FollowerEvents.afterFragment(run.model, fragment,
      event -> isInside(event) || event instanceof MessageModel_V001 carried && group.contains(carried));
  }

  /** @return how far the movement can go up because of the bars next to it: it stays a gap below the bars of its
   * lifelines above it and, for a bar which a self message started, a distance below the start of the outer bar (rule 9).
   * A message which tears through has no such limit. */
  double upwardCap(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    if (isLoneMessage(group)) {
      return Double.POSITIVE_INFINITY;
    }
    double cap = HangingBars.up(layout, group);
    return bar == null ? cap : Math.min(cap, NestedBarLimits.of(model, layout, bar).up());
  }

  private List<MessageModel_V001> seeds(SequenceDiagramLayout layout) {
    if (message != null) {
      return List.of(message);
    }
    if (fragment != null) {
      return fragment.contents().stream().filter(MessageModel_V001.class::isInstance)
        .map(MessageModel_V001.class::cast).toList();
    }
    ActivationArea area = layout.areaOf(bar);
    if (area == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    return List.copyOf(layout.messagesAtBar(area));
  }
}

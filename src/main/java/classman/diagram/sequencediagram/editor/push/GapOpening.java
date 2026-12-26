package classman.diagram.sequencediagram.editor.push;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.FragmentArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Makes the room which something that has just been put into the diagram or moved down needs, and no more, by moving the
 * events which follow it in the time down together: all by the same distance, so that no distance between the events
 * below it changes. The bars which reach over the gap get longer by that, because their end messages move, and the bars
 * below move with their messages. The distance is the least which keeps the text of every follower clear of the arrows
 * above it (the layout tells), and the bars of the followers a gap away from the bars above them which are new or have
 * grown; nothing moves if that is none.
 */
final class GapOpening {
  private static final int MAX_PASSES = 50;
  private final PushRun run;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final SequenceDiagramLayout pending;
  private final List<EventModel_V001> followers;
  private final Map<EventModel_V001, Double> before = new IdentityHashMap<>();
  private final Set<EventModel_V001> startsOfRuns = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Set<String> followerIds = new HashSet<>();

  /** @param pending the layout before the change, in which nothing has moved yet
   * @param followers the events which move down together, in the order of the time */
  GapOpening(PushRun run, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
             SequenceDiagramLayout pending, List<EventModel_V001> followers) {
    this.run = run;
    this.layouter = layouter;
    this.pending = pending;
    this.followers = followers;
    for (EventModel_V001 follower : followers) {
      before.put(follower, placeOf(follower));
      if (follower.id != null) {
        followerIds.add(follower.id);
      }
    }
    findStartsOfRuns();
  }

  /** Moves what follows down as far as it has to be.
   * @throws IllegalStateException if the distance doesn't settle */
  void open() {
    if (followers.isEmpty()) {
      return;
    }
    double shift = 0;
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      moveFollowers(shift);
      SequenceDiagramLayout layout = layouter.apply(run.model);
      double needed = Math.max(Math.max(neededForFollowers(layout, shift), neededForBars(layout)),
        Math.max(Math.max(neededForFragments(layout, shift), neededForHiddenEnds(layout)),
          neededForNewSelfCalls(layout)));
      if (needed <= PushRun.SAME_Y) {
        return;
      }
      shift += needed;
    }
    throw new IllegalStateException("The room for the change doesn't settle");
  }

  /** A follower with no y flows along with the event before it. If that is not a follower, which stays, it would not move
   * with the others, so such a follower is the start of a run which gets a y. */
  private void findStartsOfRuns() {
    boolean isPreviousFollower = false;
    for (AbstractElementModel_V001 element : run.model.allElements()) {
      if (!FollowerEvents.isEvent(element)) {
        continue;
      }
      boolean isFollower = followers.contains(element);
      if (isFollower && !isPreviousFollower) {
        startsOfRuns.add((EventModel_V001) element);
      }
      isPreviousFollower = isFollower;
    }
  }

  private double placeOf(EventModel_V001 event) {
    return event instanceof FragmentModel_V001 fragment ? pending.areaOf(fragment).box.y : run.baseline.of(event);
  }

  /** Writes the y of the start of each run of followers, which the layout would otherwise let flow along with what stays,
   * and, once there is a shift, of every follower which has a y; the others flow along. Nothing is written for a follower
   * which has a y while nothing has to move: its y says where it is. */
  private void moveFollowers(double shift) {
    for (EventModel_V001 follower : followers) {
      boolean isWritten = follower.y != null ? shift > 0 : startsOfRuns.contains(follower);
      if (isWritten) {
        run.place(follower, before.get(follower) + shift);
      }
    }
  }

  /** @return how much the most displaced follower stands lower than the y written for it: the layout has put it further
   * down to keep its text clear of an arrow above it */
  private double neededForFollowers(SequenceDiagramLayout layout, double shift) {
    EventPlaces places = new EventPlaces(layout);
    double needed = 0;
    for (EventModel_V001 follower : followers) {
      double now = follower instanceof FragmentModel_V001 fragment ? layout.areaOf(fragment).box.y
        : places.of(follower);
      needed = Math.max(needed, now - (before.get(follower) + shift));
    }
    return needed;
  }

  /** @return how much further down the bars of the followers have to stand to keep a gap to a bar above them, which is new
   * or has grown because its messages moved */
  private double neededForBars(SequenceDiagramLayout layout) {
    double needed = 0;
    for (ActivationArea above : layout.activationAreas) {
      if (!belongsToFollowers(above.activation) && !run.hasNewEnd(above.activation)) {
        needed = Math.max(needed, neededBelow(layout, above));
      }
    }
    return needed;
  }

  private double neededBelow(SequenceDiagramLayout layout, ActivationArea above) {
    Rectangle2D.Double aboveBefore = run.baselineBar(above.activation);
    double bottomBefore = aboveBefore != null ? aboveBefore.getMaxY() : above.bar.getY();
    if (above.bar.getMaxY() <= bottomBefore + PushRun.ROUNDING) {
      return 0;
    }
    double needed = 0;
    for (ActivationArea below : layout.activationAreas) {
      Rectangle2D.Double belowBefore = run.baselineBar(below.activation);
      if (belowBefore != null && belongsToFollowers(below.activation)
          && below.activation.lifelineId.equals(above.activation.lifelineId)
          && belowBefore.getY() >= bottomBefore - PushRun.ROUNDING) {
        needed = Math.max(needed, above.bar.getMaxY() + ActivationArea.NESTING_GAP - below.bar.getY());
      }
    }
    return needed;
  }

  /** @return how much further down the followers have to stand so that their distance to the bottom of a fragment stays
   * as it was, if the fragment holds the change and has grown: a row with a y may stand right below a box, closer than
   * the rows which flow, so the layout alone would let the distance shrink */
  private double neededForFragments(SequenceDiagramLayout layout, double shift) {
    double needed = 0;
    for (FragmentArea old : pending.fragmentAreas) {
      double growth = layout.areaOf(old.fragment).box.getMaxY() - old.box.getMaxY();
      if (growth > PushRun.ROUNDING && !followers.contains(old.fragment) && !run.isWanted(old.fragment)
          && hasFollowerBelow(old)) {
        needed = Math.max(needed, growth - shift);
      }
    }
    return needed;
  }

  /** @return how much further down the followers have to stand so that none of their arrow ends which hang at another bar
   * of the lifeline, below a bar which has grown, is hidden behind it: they keep a gap to the bottom of that bar, and the
   * bars which hold them get longer through their moved messages */
  private double neededForHiddenEnds(SequenceDiagramLayout layout) {
    double needed = 0;
    for (ActivationArea grown : layout.activationAreas) {
      Rectangle2D.Double grownBefore = run.baselineBar(grown.activation);
      boolean hasGrown = grownBefore != null && grown.bar.getMaxY() > grownBefore.getMaxY() + PushRun.ROUNDING;
      if (!hasGrown || belongsToFollowers(grown.activation)) {
        continue;
      }
      for (EventModel_V001 follower : followers) {
        if (follower instanceof MessageModel_V001 message) {
          needed = Math.max(needed, neededForEndsOf(layout, grown, grownBefore.getMaxY(), message));
        }
      }
    }
    return needed;
  }

  private double neededForEndsOf(SequenceDiagramLayout layout, ActivationArea grown, double bottomBefore,
                                 MessageModel_V001 message) {
    double needed = 0;
    for (boolean atStart : new boolean[] {true, false}) {
      boolean hasBar = atStart || !message.kind.endsAtMiddleOfLifeline();
      ActivationArea holder = hasBar ? layout.activationOf(message, atStart) : null;
      boolean isHung = holder != null && holder != grown
        && holder.activation.lifelineId.equals(grown.activation.lifelineId);
      if (isHung && pending.areaOf(message).yOf(atStart) >= bottomBefore - PushRun.ROUNDING) {
        needed = Math.max(needed,
          grown.bar.getMaxY() + ActivationArea.NESTING_GAP - layout.areaOf(message).yOf(atStart));
      }
    }
    return needed;
  }

  /** @return how much further down the followers have to stand so that the bar which a new self message starts lies inside
   * of the bar it leaves: that bar ends at a follower and gets longer with it, see {@link SelfCallNesting}. A bar which
   * ends at an event which stays gets an extension instead, from {@link ContainSelfCalls}. */
  private double neededForNewSelfCalls(SequenceDiagramLayout layout) {
    double needed = 0;
    for (ActivationArea nested : layout.activationAreas) {
      ActivationArea outer = run.baselineBar(nested.activation) == null
        ? layout.outerBarOf(nested) : null;
      if (outer != null && followerIds.contains(outer.activation.toId)) {
        needed = Math.max(needed, SelfCallNesting.requiredBottom(nested) - outer.bar.getMaxY());
      }
    }
    return needed;
  }

  private boolean hasFollowerBelow(FragmentArea area) {
    return followers.stream().anyMatch(follower -> before.get(follower) >= area.box.getMaxY() - PushRun.ROUNDING);
  }

  private boolean belongsToFollowers(ActivationModel_V001 activation) {
    return followerIds.contains(activation.fromId);
  }
}

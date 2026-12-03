package classman.sequencediagram.editor.push;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.FragmentModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Makes the room which a message that has just been completed needs, and no more, by moving everything which follows it in
 * the time down together: all by the same distance, so that no distance between the messages below it changes. The bars
 * which reach over the gap get longer by that, because their end messages move, and the bars below move with their
 * messages. The distance is the least which keeps the text of the first message below clear of the arrow of the new one,
 * and the bars which come after a new short bar a gap away from it; nothing moves if that is none.
 */
final class GapOpening {
  private static final int MAX_PASSES = 50;
  private static final double SAME_Y = 0.01;
  private final PushRun run;
  private final Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter;
  private final SequenceDiagramLayout pending;
  private final List<EventModel_V001> followers = new ArrayList<>();
  private final Map<EventModel_V001, Double> before = new IdentityHashMap<>();

  /** @param pending the layout before the message was completed, in which nothing has moved yet */
  GapOpening(PushRun run, Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
             SequenceDiagramLayout pending, MessageModel_V001 message) {
    this.run = run;
    this.layouter = layouter;
    this.pending = pending;
    collectFollowers(message);
  }

  /** Moves what follows the message down as far as it has to be. */
  void open() {
    double shift = 0;
    for (int pass = 0; pass < MAX_PASSES && !followers.isEmpty(); pass++) {
      moveFollowers(shift);
      SequenceDiagramLayout layout = layouter.apply(run.model);
      double needed = Math.max(neededForFirst(layout, shift), neededForBars(layout));
      if (needed <= SAME_Y) {
        return;
      }
      shift += needed;
    }
  }

  private void collectFollowers(MessageModel_V001 message) {
    boolean isAfter = false;
    for (AbstractElementModel_V001 element : run.model.allElements()) {
      if (element == message) {
        isAfter = true;
      }
      else if (isAfter && isEvent(element)) {
        followers.add((EventModel_V001) element);
        before.put((EventModel_V001) element, placeOf((EventModel_V001) element));
      }
    }
  }

  private boolean isEvent(AbstractElementModel_V001 element) {
    return element instanceof MessageModel_V001 || element instanceof DestroyModel_V001
      || element instanceof FragmentModel_V001;
  }

  private double placeOf(EventModel_V001 event) {
    return event instanceof FragmentModel_V001 fragment ? pending.areaOf(fragment).box.y : run.baseline.of(event);
  }

  /** Writes the y of every follower which has one, and of the first one, which the layout would otherwise let flow along
   * with the new message; the others flow along with the first. */
  private void moveFollowers(double shift) {
    for (EventModel_V001 follower : followers) {
      if (follower.y != null || follower == followers.get(0)) {
        run.place(follower, before.get(follower) + shift);
      }
    }
  }

  /** @return how much the first follower stands lower than the y written for it: the layout has put it further down to keep
   * its text clear of the arrow of the new message */
  private double neededForFirst(SequenceDiagramLayout layout, double shift) {
    EventModel_V001 first = followers.get(0);
    double now = first instanceof FragmentModel_V001 fragment ? layout.areaOf(fragment).box.y
      : new EventPlaces(layout).of(first);
    return now - (before.get(first) + shift);
  }

  /** @return how much further down the bars below a new bar have to stand to keep a gap to it */
  private double neededForBars(SequenceDiagramLayout layout) {
    double needed = 0;
    for (ActivationArea added : layout.activationAreas) {
      if (run.baselineBar(added.activation) != null) {
        continue;
      }
      for (ActivationArea below : layout.activationAreas) {
        Rectangle2D.Double belowBefore = run.baselineBar(below.activation);
        if (belowBefore != null && below.activation.lifelineId.equals(added.activation.lifelineId)
            && belowBefore.getY() >= added.bar.getY() - PushRun.ROUNDING) {
          needed = Math.max(needed, added.bar.getMaxY() + ActivationArea.NESTING_GAP - below.bar.getY());
        }
      }
    }
    return needed;
  }
}

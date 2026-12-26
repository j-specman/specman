package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** How far a group of messages can move up: until the first of them meets what doesn't move with it, which is the row
 * of the event before it on one of its lifelines, an operand, or the heads. The layout tells: the group is let loose,
 * everything else is held where it is, and the layout flows the group as far up as it can go. */
final class UpwardLimit {
  private UpwardLimit() {
  }

  /** @param passable the events with a lifeline in common with the group which don't stop it, because it may tear through
   * them
   * @return the distance which the whole group can move up; the model is as before the call */
  static double of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                   Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter, Set<MessageModel_V001> group,
                   List<Barrier> barriers) {
    Set<EventModel_V001> passable = Barrier.passedEventsOf(barriers);
    return of(model, baseline, layouter, group, group, barriers,
      scratch -> new ReorderMovedUp(group, event -> Double.NEGATIVE_INFINITY, passable)
        .reorder(scratch, scratch.baseline));
  }

  /** @param loosened the events which are let loose, messages, destroys and fragments
   * @param measured the events whose room above counts: those of the loosened ones which meet what does not move with
   * them. Events which only move along with a fragment keep their distance to it and are not measured.
   * @param reordering puts the loosened events before the events above which they may pass, null for none
   * @return the distance which the measured events can move up; the model is as before the call */
  static double of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                   Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter,
                   Set<? extends EventModel_V001> loosened, Set<? extends EventModel_V001> measured,
                   List<Barrier> barriers, Consumer<PushRun> reordering) {
    PushRun scratch = new PushRun(model, baseline);
    Set<EventModel_V001> passable = Barrier.passedEventsOf(barriers);
    try {
      EndRelease.apply(scratch, baseline, Barrier.releasedEndsOf(barriers));
      for (EventModel_V001 event : model.timeline()) {
        int held = (int) Math.ceil(scratch.baseline.of(event));
        scratch.edits.setY(event, loosened.contains(event) ? Integer.valueOf(0) : passable.contains(event) ? null : held);
      }
      for (FragmentModel_V001 fragment : model.fragments()) {
        if (loosened.contains(fragment)) {
          scratch.edits.setY(fragment, 0);
        }
      }
      if (reordering != null) {
        reordering.accept(scratch);
      }
      SequenceDiagramLayout loosenedLayout = layouter.apply(model);
      EventPlaces loosenedPlaces = new EventPlaces(loosenedLayout);
      double limit = Double.POSITIVE_INFINITY;
      for (EventModel_V001 event : measured) {
        limit = Math.min(limit, FragmentGroup.placeOf(event, baseline, scratch.baseline)
          - FragmentGroup.placeOf(event, loosenedLayout, loosenedPlaces));
      }
      return limit;
    }
    finally {
      scratch.edits.revert();
    }
  }
}

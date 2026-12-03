package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.Set;
import java.util.function.Function;

/** How far a group of messages can move up: until the first of them meets what doesn't move with it, which is the row
 * of the event before it on one of its lifelines, an operand, or the heads. The layout tells: the group is let loose,
 * everything else is held where it is, and the layout flows the group as far up as it can go. */
final class UpwardLimit {
  private UpwardLimit() {
  }

  /** @return the distance which the whole group can move up; the model is as before the call */
  static double of(SequenceDiagramModel_V001 model, SequenceDiagramLayout baseline,
                   Function<SequenceDiagramModel_V001, SequenceDiagramLayout> layouter, Set<MessageModel_V001> group) {
    PushRun scratch = new PushRun(model, baseline);
    try {
      for (EventModel_V001 event : model.timeline()) {
        int held = (int) Math.ceil(scratch.baseline.of(event));
        scratch.edits.setY(event, group.contains(event) ? 0 : held);
      }
      new ReorderMovedUp(group, event -> Double.NEGATIVE_INFINITY).reorder(scratch, scratch.baseline);
      EventPlaces loosened = new EventPlaces(layouter.apply(model));
      double limit = Double.POSITIVE_INFINITY;
      for (MessageModel_V001 message : group) {
        limit = Math.min(limit, scratch.baseline.of(message) - loosened.of(message));
      }
      return limit;
    }
    finally {
      scratch.edits.revert();
    }
  }
}

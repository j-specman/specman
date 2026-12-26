package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceBarLinks_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Takes the ends of messages out of the bars they hang at, as the drag of a message beyond its bars does (rule 11 of the
 * editor specification): the end doesn't name its bar any more, so the layout lets it hang at the bar which is at its y,
 * and a bar which the message ended ends at the last message which stays at it now, without an extension. */
final class EndRelease {
  private EndRelease() {
  }

  /** @param baseline the layout before the push, in which the ends hang at their bars */
  static void apply(PushRun run, SequenceDiagramLayout baseline, List<ReleasedEnd> released) {
    Set<ActivationModel_V001> endedBars = Collections.newSetFromMap(new IdentityHashMap<>());
    for (ReleasedEnd end : released) {
      ActivationArea bar = baseline.activationOf(end.message, end.atStart);
      if (bar != null && end.message.id != null && end.message.id.equals(bar.activation.toId)) {
        endedBars.add(bar.activation);
      }
      run.edits.setActivationName(end.message, end.atStart, null);
    }
    for (ActivationModel_V001 bar : endedBars) {
      String last = SequenceBarLinks_V001.lastMessageAt(bar, run.model.messages(), message -> false);
      run.edits.setEnd(bar, last, 0);
    }
  }
}

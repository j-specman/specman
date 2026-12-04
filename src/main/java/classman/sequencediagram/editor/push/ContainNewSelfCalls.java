package classman.sequencediagram.editor.push;

import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** A new self message near the end of its bar: the bar reaches down to hold the nested bar which the message starts, see
 * {@link SelfCallNesting}, by an extension. A bar which ends at a message that moves down is longer already then, and this
 * writes nothing. */
final class ContainNewSelfCalls implements PushRule {

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    for (ActivationArea nested : layout.activationAreas) {
      if (run.baselineBar(nested.activation) != null) {
        continue;
      }
      ActivationArea outer = SelfCallNesting.outerOf(run.model, layout, nested);
      if (outer == null || outer.activation.toId == null) {
        continue;
      }
      double deficit = SelfCallNesting.requiredBottom(nested) - outer.bar.getMaxY();
      if (deficit > PushRun.SAME_Y) {
        return run.extend(outer.activation, deficit);
      }
    }
    return false;
  }
}

package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;

/** A bar which a self message started reaches out of the bar it leaves: the outer bar gets an extension which reaches down
 * to the nested bar, see {@link SelfCallNesting}. This is the case for a new self message near the end of its bar, and
 * for a move which has made the outer bar end above a nested bar which fitted before (its end message went elsewhere,
 * or the last message at it is now the self message). A bar which ends at a message that moves down is longer already,
 * and a nested bar which did not fit before the move is not the move's business. */
final class ContainSelfCalls implements PushRule {

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    for (ActivationArea nested : layout.activationAreas) {
      ActivationArea outer = layout.outerBarOf(nested);
      if (outer == null || outer.activation.toId == null || !isToFit(run, nested, outer)) {
        continue;
      }
      double deficit = SelfCallNesting.requiredBottom(nested) - outer.bar.getMaxY();
      if (deficit > PushRun.SAME_Y) {
        return run.extend(outer.activation, deficit);
      }
    }
    return false;
  }

  /** @return true for a new nested bar, and for one which lay inside of the outer bar before the move */
  private static boolean isToFit(PushRun run, ActivationArea nested, ActivationArea outer) {
    Rectangle2D.Double nestedBefore = run.baselineBar(nested.activation);
    Rectangle2D.Double outerBefore = run.baselineBar(outer.activation);
    return nestedBefore == null || outerBefore != null
      && nestedBefore.getMaxY() + ActivationArea.NESTING_GAP <= outerBefore.getMaxY() + PushRun.ROUNDING;
  }
}

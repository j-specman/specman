package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;

/** An activation which reaches further down than it did, or a new one, pushes the activations of its lifeline which came
 * after it away, so that they stay a gap below it and the bars don't overlap (rules 5, 8 and 11). Their messages move,
 * and the rest follows from that, again and again. The rows stand close together when the user has put them so, so the
 * layout alone doesn't keep the bars apart. */
final class PushFollowers implements PushRule {
  private static final double SAME_Y = 0.01;

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (ActivationArea above : layout.activationAreas) {
      if (run.hasNewEnd(above.activation)) {
        continue;
      }
      double bottomBefore = bottomBefore(run, above);
      if (above.bar.getMaxY() <= bottomBefore + PushRun.ROUNDING) {
        continue;
      }
      for (ActivationArea below : layout.activationAreas) {
        if (isFollower(run, above, bottomBefore, below)) {
          written |= keepGapBelow(run, layout, places, above, below);
        }
      }
    }
    return written;
  }

  /** @return where the bar ended before the push; a bar which is new counts as having been only its top before */
  private double bottomBefore(PushRun run, ActivationArea bar) {
    Rectangle2D.Double before = run.baselineBar(bar.activation);
    return before != null ? before.getMaxY() : bar.bar.getY();
  }

  private boolean isFollower(PushRun run, ActivationArea above, double aboveBottomBefore, ActivationArea below) {
    Rectangle2D.Double belowBefore = run.baselineBar(below.activation);
    return below != above && belowBefore != null && below.activation.lifelineId.equals(above.activation.lifelineId)
      && belowBefore.getY() >= aboveBottomBefore - PushRun.ROUNDING;
  }

  private boolean keepGapBelow(PushRun run, SequenceDiagramLayout layout, EventPlaces places, ActivationArea above,
                               ActivationArea below) {
    double top = above.bar.getMaxY() + ActivationArea.NESTING_GAP;
    if (below.bar.getY() >= top - SAME_Y) {
      return false;
    }
    double shift = top - run.baselineBar(below.activation).getY();
    boolean written = false;
    for (MessageModel_V001 message : layout.messagesAtBar(below)) {
      written |= run.raise(message, run.baseline.of(message) + shift, places);
    }
    return written;
  }
}

package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** How far down the bottom of a bar may be put while the user drags it, given the other bars of its lifeline: a bar
 * holds the bars which it holds now, so it stays a gap lower than they are; it is held by a bar which holds it now, so
 * it stays a gap higher than that; it doesn't end inside a bar which lies below it, but at its top or at its bottom; and it
 * doesn't reach beyond the X which ends its lifeline, if it has one. */
final class ActivationReach {
  /** The extension is a whole number, so a bar may stand a little less than a unit lower than it was put. */
  private static final double ROUNDING = 1;
  private final double lowest;
  private final double highest;
  private final List<Rectangle2D> barsBelow;

  private ActivationReach(double lowest, double highest, List<Rectangle2D> barsBelow) {
    this.lowest = lowest;
    this.highest = highest;
    this.barsBelow = barsBelow;
  }

  /** @param isLifelineEnded true if a delete or destroy ends the lifeline of the bar: only then there is a bottom to
   * stop at, otherwise the lifeline grows below the bar as far as the user pulls it */
  static ActivationReach of(ActivationArea own, SequenceDiagramLayout layout, boolean isLifelineEnded) {
    LifelineArea lifeline = layout.lifelineAreaWithId(own.activation.lifelineId);
    double lowest = own.bar.getY();
    double highest = isLifelineEnded ? lifeline.lineBottom : Double.POSITIVE_INFINITY;
    List<Rectangle2D> barsBelow = new ArrayList<>();
    for (ActivationArea other : layout.activationAreas) {
      if (other == own || !other.activation.lifelineId.equals(own.activation.lifelineId)) {
        continue;
      }
      if (holds(own.bar, other.bar)) {
        lowest = Math.max(lowest, other.bar.getMaxY() + ActivationArea.NESTING_GAP);
      }
      else if (holds(other.bar, own.bar)) {
        highest = Math.min(highest, other.bar.getMaxY() - ActivationArea.NESTING_GAP);
      }
      else if (other.bar.getY() >= own.bar.getMaxY() - ROUNDING) {
        barsBelow.add(other.bar);
      }
    }
    return new ActivationReach(lowest, highest, barsBelow);
  }

  private static boolean holds(Rectangle2D outer, Rectangle2D inner) {
    return inner.getY() >= outer.getY() - ROUNDING && inner.getMaxY() <= outer.getMaxY() + ROUNDING;
  }

  /** @return the bottom which the bar may have that is nearest to the wanted one */
  double allowedNear(double wanted) {
    double bottom = Math.max(lowest, Math.min(highest, wanted));
    for (Rectangle2D bar : barsBelow) {
      if (bottom > bar.getY() && bottom < bar.getMaxY()) {
        boolean isNearerToTop = bottom - bar.getY() < bar.getMaxY() - bottom;
        bottom = isNearerToTop || bar.getMaxY() > highest ? bar.getY() : bar.getMaxY();
      }
    }
    return bottom;
  }
}

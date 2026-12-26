package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fixes the places of the lifelines of a diagram while one of them is changed by dragging. A lifeline without a
 * position stands where the layout puts it, depending on the lifelines before it: so on the first change all of them
 * get the position they have, and only the dragged lifeline changes after that. Everything can be put back. */
class LifelinePositionFreezer {
  private final SequenceDiagramLayout startLayout;
  private final List<LifelineModel_V001> lifelines;
  private Map<LifelineModel_V001, Integer> positionsBefore;

  /** @param startLayout the diagram as it is before the first change */
  LifelinePositionFreezer(SequenceDiagramLayout startLayout, List<LifelineModel_V001> lifelines) {
    this.startLayout = startLayout;
    this.lifelines = lifelines;
  }

  boolean isFrozen() { return positionsBefore != null; }

  /** Remembers all positions and gives each lifeline without one the position it has in the start layout. Does
   * nothing if that was done already. */
  void freeze() {
    if (positionsBefore != null) {
      return;
    }
    positionsBefore = new LinkedHashMap<>();
    for (LifelineModel_V001 lifeline : lifelines) {
      positionsBefore.put(lifeline, lifeline.x);
      LifelineArea area = startLayout.areaOf(lifeline);
      if (lifeline.x == null && area != null) {
        lifeline.x = (int) Math.round(area.centerX());
      }
    }
  }

  /** Puts all positions back as they were before {@link #freeze}. */
  void restore() {
    if (positionsBefore != null) {
      positionsBefore.forEach((lifeline, position) -> lifeline.x = position);
      positionsBefore = null;
    }
  }
}

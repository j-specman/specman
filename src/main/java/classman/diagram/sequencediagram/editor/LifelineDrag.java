package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.editor.push.PushSolver;
import classman.diagram.sequencediagram.editor.push.SequenceModelEdits;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The dragging of one lifeline, or of several together, sideways. It changes the positions in the model as the mouse
 * moves and can put them back. The other lifelines keep their places, see {@link LifelinePositionFreezer}. Several heads
 * move by the same distance and stop together at the left edge, so they keep their distances. Rows which the layout pushes
 * down on the way, because a fragment gets wider, take the bars they hang at along. */
class LifelineDrag extends LifelineGesture {
  private final SequenceDiagramModel_V001 model;
  private final PushSolver solver;
  private final SequenceDiagramLayout startLayout;
  private final double pressedX;
  private final Map<LifelineModel_V001, Double> startCenters = new LinkedHashMap<>();
  private final Map<LifelineModel_V001, Integer> smallestCenters = new LinkedHashMap<>();
  private SequenceModelEdits barEdits;

  /** @param startLayout the diagram before the drag */
  LifelineDrag(SequenceDiagramModel_V001 model, PushSolver solver, List<LifelineModel_V001> lifelines, double pressedX,
               SequenceDiagramLayout startLayout, LifelinePositionFreezer freezer) {
    super(lifelines, freezer);
    this.model = model;
    this.solver = solver;
    this.startLayout = startLayout;
    this.pressedX = pressedX;
    for (LifelineModel_V001 lifeline : lifelines) {
      LifelineArea area = startLayout.areaOf(lifeline);
      startCenters.put(lifeline, area.centerX());
      smallestCenters.put(lifeline, (int) Math.ceil(area.head.getWidth() / 2));
    }
  }

  /** Puts the lifelines where they are when the mouse is at the given point, but not so far left that a head crosses the
   * left edge of the diagram, which is at x = 0. The y of the mouse doesn't matter: a lifeline only moves sideways. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    revertBarEdits();
    long distance = Math.max(leastDistance(), Math.round(at.getX() - pressedX));
    for (LifelineModel_V001 lifeline : lifelines) {
      lifeline.x = Math.max(smallestCenters.get(lifeline), (int) Math.round(startCenters.get(lifeline) + distance));
    }
    barEdits = solver.coverMovedMessages(model, startLayout);
  }

  /** @return how far left the lifelines may go, so that none gets over the left edge */
  private long leastDistance() {
    double least = Double.NEGATIVE_INFINITY;
    for (LifelineModel_V001 lifeline : lifelines) {
      least = Math.max(least, smallestCenters.get(lifeline) - startCenters.get(lifeline));
    }
    return (long) Math.floor(least);
  }

  /** Puts everything back where it was before the first move. */
  @Override
  public void cancel() {
    revertBarEdits();
    freezer.restore();
  }

  private void revertBarEdits() {
    if (barEdits != null) {
      barEdits.revert();
      barEdits = null;
    }
  }
}

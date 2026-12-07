package classman.sequencediagram.editor;

import classman.sequencediagram.editor.push.PushSolver;
import classman.sequencediagram.editor.push.SequenceModelEdits;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;

/** The dragging of one lifeline sideways. It changes the position in the model as the mouse moves and can put it back.
 * The other lifelines keep their places, see {@link LifelinePositionFreezer}. Rows which the layout pushes down on the way,
 * because a fragment gets wider, take the bars they hang at along. */
class LifelineDrag extends LifelineGesture {
  private final SequenceDiagramModel_V001 model;
  private final PushSolver solver;
  private final SequenceDiagramLayout startLayout;
  private final double pressedX;
  private final double startCenterX;
  private final int smallestCenterX;
  private SequenceModelEdits barEdits;

  /** @param startLayout the diagram before the drag */
  LifelineDrag(SequenceDiagramModel_V001 model, PushSolver solver, LifelineModel_V001 lifeline, double pressedX,
               SequenceDiagramLayout startLayout, LifelinePositionFreezer freezer) {
    super(lifeline, freezer);
    this.model = model;
    this.solver = solver;
    this.startLayout = startLayout;
    LifelineArea area = startLayout.areaOf(lifeline);
    this.pressedX = pressedX;
    this.startCenterX = area.centerX();
    this.smallestCenterX = (int) Math.ceil(area.head.getWidth() / 2);
  }

  /** Puts the lifeline where it is when the mouse is at the given point, but not so far left that its head crosses the
   * left edge of the diagram, which is at x = 0. The y of the mouse doesn't matter: a lifeline only moves sideways. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    revertBarEdits();
    lifeline.x = Math.max(smallestCenterX, (int) Math.round(startCenterX + at.getX() - pressedX));
    barEdits = solver.coverMovedMessages(model, startLayout);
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

package classman.sequencediagram.editor;

import classman.common.editor.SelectionMarks;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The dragging of a handle at the end of a message towards another lifeline, only sideways: the message keeps its y.
 * It shows the line as it would be, the head of the lifeline the end would hang at, and the bar it would hang at, or a
 * dashed frame where a new bar would be made; the sides of a fragment stop the line. Nothing is written yet, so the drag
 * has not moved anything however far the mouse goes. */
class MessageEndDrag implements DiagramGesture {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;
  private final MessageArea area;
  private final boolean isSourceEnd;
  private final double tolerance;
  private final FragmentBarrier barrier;
  private double mouseX;
  private LifelineArea target;

  /** @param layout the layout of the diagram as it is when the handle is pressed
   * @param isSourceEnd true for the handle at the start of the arrow, false for the one at its end
   * @param tolerance how far from the line of a lifeline the mouse may be to be at it */
  MessageEndDrag(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, MessageArea area, boolean isSourceEnd,
                 double tolerance) {
    this.model = model;
    this.layout = layout;
    this.area = area;
    this.isSourceEnd = isSourceEnd;
    this.tolerance = tolerance;
    this.barrier = new FragmentBarrier(layout, Math.round(area.arrowY));
    this.mouseX = isSourceEnd ? area.fromX : area.toX;
  }

  @Override
  public boolean hasMoved() { return false; }

  @Override
  public void to(Point2D at) {
    mouseX = at.getX();
    LifelineArea hit = layout.areaAt(new Point2D.Double(mouseX, area.arrowY), tolerance);
    target = hit != null && canHangAt(hit) ? hit : null;
  }

  @Override
  public void cancel() {
  }

  private boolean canHangAt(LifelineArea lifeline) {
    String id = lifeline.lifeline.id;
    String ownId = isSourceEnd ? area.message.fromId : area.message.toId;
    String otherId = isSourceEnd ? area.message.toId : area.message.fromId;
    return id != null && !id.equals(ownId) && !id.equals(otherId) && !model.isEnded(id)
      && barrier.reaches(lifeline.centerX());
  }

  @Override
  public SelectionMarks marks() {
    double fixedX = isSourceEnd ? area.toX : area.fromX;
    Line2D line = new Line2D.Double(fixedX, area.arrowY, barrier.clamp(mouseX), area.arrowY);
    List<Rectangle2D> frames = new ArrayList<>();
    List<Rectangle2D> dashedPlaces = new ArrayList<>();
    if (target != null) {
      frames.add(target.head);
      addBarMark(frames, dashedPlaces);
    }
    return SelectionMarks.hanging(line, frames, dashedPlaces);
  }

  /** The bar there is at the y is framed, but a call which ends at a running bar starts a nested one: that is a ghost.
   * Where there is no bar, a new one is a ghost. */
  private void addBarMark(List<Rectangle2D> frames, List<Rectangle2D> dashedPlaces) {
    String lifelineId = target.lifeline.id;
    boolean startsNested = !isSourceEnd && area.message.kind == MessageKind_V001.MESSAGE;
    Rectangle2D bar = BarMarks.framedBar(layout, lifelineId, area.arrowY, startsNested);
    Rectangle2D ghost = BarMarks.ghostBar(layout, lifelineId, target.centerX(), area.arrowY, startsNested);
    if (bar != null) {
      frames.add(bar);
    }
    if (ghost != null) {
      dashedPlaces.add(ghost);
    }
  }
}
